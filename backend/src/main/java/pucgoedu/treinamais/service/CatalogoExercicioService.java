package pucgoedu.treinamais.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import pucgoedu.treinamais.client.ExerciseDbClient;
import pucgoedu.treinamais.dto.external.ExerciseDbItemDto;
import pucgoedu.treinamais.dto.external.ExerciseDbMetaDto;
import pucgoedu.treinamais.dto.external.ExerciseDbPageDto;
import pucgoedu.treinamais.dto.response.CatalogoExercicioPageResponse;
import pucgoedu.treinamais.dto.response.CatalogoExercicioResponse;
import pucgoedu.treinamais.dto.response.CatalogoFiltrosResponse;
import pucgoedu.treinamais.exception.ExternalApiException;
import pucgoedu.treinamais.exception.ResourceNotFoundException;
import pucgoedu.treinamais.localModel.CatalogoExercicio;
import pucgoedu.treinamais.repository.CatalogoExercicioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CatalogoExercicioService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;
    private static final long DEFAULT_COOLDOWN_SECONDS = 60;

    // Cursores de páginas do cache local têm este prefixo, para não serem confundidos com cursores da ExerciseDB.
    static final String PREFIXO_CURSOR_CACHE = "cache:";

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<List<String>> LISTA_STRINGS = new TypeReference<>() {
    };

    private final ExerciseDbClient exerciseDbClient;
    private final CatalogoExercicioRepository repository;
    private final long cacheTtlHours;
    private final long cooldownSeconds;

    private volatile CatalogoFiltrosResponse filtrosCache;
    private volatile LocalDateTime filtrosAtualizadoEm;

    // Após uma falha da ExerciseDB, as chamadas seguintes vão direto ao cache local até este instante
    // (evita esperar o timeout da API a cada requisição enquanto ela está fora do ar).
    private volatile LocalDateTime apiIndisponivelAte;

    @Autowired
    public CatalogoExercicioService(
            ExerciseDbClient exerciseDbClient,
            CatalogoExercicioRepository repository,
            @Value("${exercisedb.cache.ttl-hours:24}") long cacheTtlHours,
            @Value("${exercisedb.api.cooldown-seconds:60}") long cooldownSeconds) {
        this.exerciseDbClient = exerciseDbClient;
        this.repository = repository;
        this.cacheTtlHours = cacheTtlHours;
        this.cooldownSeconds = cooldownSeconds;
    }

    public CatalogoExercicioService(
            ExerciseDbClient exerciseDbClient,
            CatalogoExercicioRepository repository,
            long cacheTtlHours) {
        this(exerciseDbClient, repository, cacheTtlHours, DEFAULT_COOLDOWN_SECONDS);
    }

    @Transactional
    public CatalogoExercicioPageResponse buscarExercicios(
            String nome,
            String bodyPart,
            String muscle,
            String equipment,
            Integer limit,
            String after,
            boolean somenteCache) {
        int pageSize = normalizarLimit(limit);

        Integer paginaCache = extrairPaginaCache(after);
        if (paginaCache != null) {
            return buscarNoCacheLocal(nome, bodyPart, muscle, equipment, pageSize, paginaCache);
        }
        if (somenteCache) {
            return buscarNoCacheLocal(nome, bodyPart, muscle, equipment, pageSize, 0);
        }
        if (apiEmPausa()) {
            return fallbackBusca(nome, bodyPart, muscle, equipment, pageSize, after);
        }

        try {
            ExerciseDbPageDto paginaExterna = exerciseDbClient.buscarExercicios(
                    nome, bodyPart, muscle, equipment, pageSize, after);
            List<ExerciseDbItemDto> dados = paginaExterna.getData() != null
                    ? paginaExterna.getData()
                    : Collections.emptyList();

            List<CatalogoExercicio> salvos = upsertEmLote(dados);
            List<CatalogoExercicioResponse> itens = salvos.stream()
                    .map(this::converterParaResponse)
                    .collect(Collectors.toList());

            ExerciseDbMetaDto meta = paginaExterna.getMeta();
            long total = meta != null && meta.getTotal() != null ? meta.getTotal() : itens.size();
            boolean hasNext = meta != null && Boolean.TRUE.equals(meta.getHasNextPage());
            String nextCursor = meta != null ? meta.getNextCursor() : null;

            return new CatalogoExercicioPageResponse(itens, total, hasNext, nextCursor, "API");
        } catch (ExternalApiException ex) {
            // Fallback automático para o banco local em caso de rate limit (429), timeout ou indisponibilidade.
            registrarFalhaApi();
            return fallbackBusca(nome, bodyPart, muscle, equipment, pageSize, after);
        }
    }

    @Transactional
    public CatalogoExercicioResponse buscarPorExternalId(String externalId) {
        Optional<CatalogoExercicio> emCache = repository.findByExternalId(externalId);
        if (emCache.isPresent() && estaDentroDoTtl(emCache.get().getAtualizadoEm())) {
            return converterParaResponse(emCache.get());
        }

        if (apiEmPausa()) {
            return emCache.map(this::converterParaResponse)
                    .orElseThrow(() -> new ExternalApiException("API ExerciseDB temporariamente indisponível."));
        }

        try {
            ExerciseDbItemDto itemExterno = exerciseDbClient.buscarPorId(externalId)
                    .orElseThrow(() -> new ResourceNotFoundException("Exercício não encontrado no catálogo: " + externalId));

            CatalogoExercicio entidade = emCache.orElseGet(CatalogoExercicio::new);
            preencherEntidade(entidade, itemExterno);
            return converterParaResponse(repository.save(entidade));
        } catch (ExternalApiException ex) {
            registrarFalhaApi();
            if (emCache.isPresent()) {
                return converterParaResponse(emCache.get());
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public CatalogoFiltrosResponse obterFiltros() {
        if (filtrosCache != null && estaDentroDoTtl(filtrosAtualizadoEm)) {
            return filtrosCache;
        }
        if (apiEmPausa()) {
            return fallbackFiltros();
        }

        try {
            CatalogoFiltrosResponse atualizados = new CatalogoFiltrosResponse(
                    exerciseDbClient.listarBodyParts(),
                    exerciseDbClient.listarMuscles(),
                    exerciseDbClient.listarEquipments()
            );
            this.filtrosCache = atualizados;
            this.filtrosAtualizadoEm = LocalDateTime.now();
            return atualizados;
        } catch (ExternalApiException ex) {
            registrarFalhaApi();
            return fallbackFiltros();
        }
    }

    // Sem a API: usa os filtros em memória (mesmo expirados) ou, na falta deles, os valores já salvos no catálogo local.
    private CatalogoFiltrosResponse fallbackFiltros() {
        if (filtrosCache != null) {
            return filtrosCache;
        }
        List<String> bodyParts = valoresDistintos(repository.listarBodyPartsBrutos());
        List<String> muscles = valoresDistintos(repository.listarTargetMusclesBrutos());
        List<String> equipments = valoresDistintos(repository.listarEquipmentsBrutos());
        if (bodyParts.isEmpty() && muscles.isEmpty() && equipments.isEmpty()) {
            throw new ExternalApiException("API ExerciseDB indisponível e catálogo local vazio.");
        }
        return new CatalogoFiltrosResponse(bodyParts, muscles, equipments);
    }

    private List<String> valoresDistintos(List<String> brutos) {
        if (brutos == null) {
            return Collections.emptyList();
        }
        return brutos.stream()
                .flatMap(raw -> deJson(raw, ",").stream())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    // Falha da API durante a busca: a 1ª página vem do cache local; numa página seguinte (cursor da API)
    // não dá para continuar a mesma sequência no cache, então devolve página vazia mantendo o cursor
    // para o app tentar de novo, em vez de repetir a 1ª página do cache (que duplicaria itens na lista).
    private CatalogoExercicioPageResponse fallbackBusca(
            String nome,
            String bodyPart,
            String muscle,
            String equipment,
            int pageSize,
            String after) {
        if (after != null && !after.isBlank()) {
            return new CatalogoExercicioPageResponse(Collections.emptyList(), 0, true, after, "CACHE");
        }
        return buscarNoCacheLocal(nome, bodyPart, muscle, equipment, pageSize, 0);
    }

    private CatalogoExercicioPageResponse buscarNoCacheLocal(
            String nome,
            String bodyPart,
            String muscle,
            String equipment,
            int pageSize,
            int pagina) {
        Page<CatalogoExercicio> page = repository.buscarPorFiltros(
                normalizarFiltro(nome),
                normalizarFiltro(bodyPart),
                normalizarFiltro(muscle),
                normalizarFiltro(equipment),
                PageRequest.of(pagina, pageSize, Sort.by("nome").and(Sort.by("id")))
        );

        List<CatalogoExercicioResponse> itens = page.getContent().stream()
                .map(this::converterParaResponse)
                .collect(Collectors.toList());

        String nextCursor = page.hasNext() ? PREFIXO_CURSOR_CACHE + (pagina + 1) : null;
        return new CatalogoExercicioPageResponse(itens, page.getTotalElements(), page.hasNext(), nextCursor, "CACHE");
    }

    private Integer extrairPaginaCache(String after) {
        if (after == null || !after.startsWith(PREFIXO_CURSOR_CACHE)) {
            return null;
        }
        try {
            return Math.max(0, Integer.parseInt(after.substring(PREFIXO_CURSOR_CACHE.length())));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private boolean apiEmPausa() {
        LocalDateTime ate = apiIndisponivelAte;
        return ate != null && LocalDateTime.now().isBefore(ate);
    }

    private void registrarFalhaApi() {
        if (cooldownSeconds > 0) {
            apiIndisponivelAte = LocalDateTime.now().plusSeconds(cooldownSeconds);
        }
    }

    private List<CatalogoExercicio> upsertEmLote(List<ExerciseDbItemDto> itensExternos) {
        if (itensExternos.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> ids = itensExternos.stream()
                .map(ExerciseDbItemDto::getExerciseId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<String, CatalogoExercicio> existentesPorId = repository.findByExternalIdIn(ids).stream()
                .collect(Collectors.toMap(CatalogoExercicio::getExternalId, Function.identity()));

        List<CatalogoExercicio> paraSalvar = new ArrayList<>();
        for (ExerciseDbItemDto dto : itensExternos) {
            if (dto.getExerciseId() == null || dto.getExerciseId().isBlank()) {
                continue;
            }
            CatalogoExercicio entidade = existentesPorId.getOrDefault(dto.getExerciseId(), new CatalogoExercicio());
            preencherEntidade(entidade, dto);
            existentesPorId.put(dto.getExerciseId(), entidade);
            paraSalvar.add(entidade);
        }

        return repository.saveAll(paraSalvar);
    }

    private void preencherEntidade(CatalogoExercicio entidade, ExerciseDbItemDto dto) {
        entidade.setExternalId(dto.getExerciseId());
        entidade.setNome(dto.getName());
        entidade.setGifUrl(dto.getGifUrl());
        entidade.setBodyParts(paraJson(dto.getBodyParts()));
        entidade.setEquipments(paraJson(dto.getEquipments()));
        entidade.setTargetMuscles(paraJson(dto.getTargetMuscles()));
        entidade.setSecondaryMuscles(paraJson(dto.getSecondaryMuscles()));
        entidade.setInstrucoes(paraJson(dto.getInstructions()));
        entidade.setAtualizadoEm(LocalDateTime.now());
    }

    private CatalogoExercicioResponse converterParaResponse(CatalogoExercicio entidade) {
        return new CatalogoExercicioResponse(
                entidade.getExternalId(),
                entidade.getNome(),
                entidade.getGifUrl(),
                deJson(entidade.getBodyParts(), ","),
                deJson(entidade.getEquipments(), ","),
                deJson(entidade.getTargetMuscles(), ","),
                deJson(entidade.getSecondaryMuscles(), ","),
                deJson(entidade.getInstrucoes(), "\n")
        );
    }

    private boolean estaDentroDoTtl(LocalDateTime atualizadoEm) {
        return atualizadoEm != null && atualizadoEm.plusHours(cacheTtlHours).isAfter(LocalDateTime.now());
    }

    private int normalizarLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private String normalizarFiltro(String valor) {
        return valor == null ? "" : valor.trim();
    }

    // As listas são gravadas como array JSON (ex.: ["upper arms","chest"]) nas colunas TEXT, para que vírgulas
    // ou quebras de linha dentro de um valor não o dividam em dois. Lista vazia vira "" (mantém os filtros LIKE).
    static String paraJson(List<String> values) {
        if (values == null) {
            return "";
        }
        List<String> limpos = values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::trim)
                .collect(Collectors.toList());
        if (limpos.isEmpty()) {
            return "";
        }
        try {
            return JSON.writeValueAsString(limpos);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Falha ao serializar lista do catálogo.", ex);
        }
    }

    // Lê o formato JSON; registros antigos (texto separado por vírgula ou quebra de linha) usam o delimitador legado.
    static List<String> deJson(String raw, String delimitadorLegado) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        String texto = raw.trim();
        if (texto.startsWith("[")) {
            try {
                List<String> valores = JSON.readValue(texto, LISTA_STRINGS);
                return valores == null ? Collections.emptyList() : valores.stream()
                        .filter(v -> v != null && !v.isBlank())
                        .collect(Collectors.toList());
            } catch (JsonProcessingException ignorado) {
                // Não era JSON válido: trata como formato legado.
            }
        }
        return Arrays.stream(texto.split(delimitadorLegado))
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .collect(Collectors.toList());
    }
}
