package com.pucgo.edu.treinamais.service;

import com.pucgo.edu.treinamais.dto.request.CriarRegistroProgressoRequest;
import com.pucgo.edu.treinamais.dto.response.RegistroProgressoResponse;
import com.pucgo.edu.treinamais.exception.ResourceNotFoundException;
import com.pucgo.edu.treinamais.localModel.Aluno;
import com.pucgo.edu.treinamais.localModel.FotoAluno;
import com.pucgo.edu.treinamais.localModel.Professor;
import com.pucgo.edu.treinamais.localModel.RegistroProgresso;
import com.pucgo.edu.treinamais.localModel.Usuario;
import com.pucgo.edu.treinamais.repository.AlunoRepository;
import com.pucgo.edu.treinamais.repository.FotoAlunoRepository;
import com.pucgo.edu.treinamais.repository.RegistroProgressoRepository;
import com.pucgo.edu.treinamais.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Registros de progresso do aluno: medidas no PostgreSQL, fotos no Silo
 * (com os metadados na tabela fotosaluno).
 */
@Service
public class ProgressoService {

    public static final int MAX_FOTOS_POR_REGISTRO = 4;

    private static final Map<String, String> EXTENSOES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final RegistroProgressoRepository registroRepository;
    private final FotoAlunoRepository fotoRepository;
    private final AlunoRepository alunoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FotoStorageService storage;

    public ProgressoService(
            RegistroProgressoRepository registroRepository,
            FotoAlunoRepository fotoRepository,
            AlunoRepository alunoRepository,
            UsuarioRepository usuarioRepository,
            FotoStorageService storage) {
        this.registroRepository = registroRepository;
        this.fotoRepository = fotoRepository;
        this.alunoRepository = alunoRepository;
        this.usuarioRepository = usuarioRepository;
        this.storage = storage;
    }

    @Transactional
    public RegistroProgressoResponse criarRegistro(
            String emailAluno,
            CriarRegistroProgressoRequest dados,
            List<MultipartFile> fotos,
            List<MultipartFile> thumbs) {

        List<MultipartFile> listaFotos = fotos != null ? fotos : List.of();
        List<MultipartFile> listaThumbs = thumbs != null ? thumbs : List.of();
        validarEntrada(dados, listaFotos, listaThumbs);

        Aluno aluno = buscarAlunoPorEmail(emailAluno);

        RegistroProgresso registro = new RegistroProgresso();
        registro.setAluno(aluno);
        registro.setDataRegistro(dados.dataRegistro());
        registro.setPesoKg(dados.pesoKg());
        registro.setPercentualGordura(dados.percentualGordura());
        registro.setCinturaCm(dados.cinturaCm());
        registro.setBracoCm(dados.bracoCm());
        registro.setObservacao(dados.observacao());

        // Se a transação for desfeita, os objetos já enviados ao Silo são apagados.
        List<String> keysEnviadas = new ArrayList<>();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    storage.removerSilenciosamente(keysEnviadas);
                }
            }
        });

        for (int i = 0; i < listaFotos.size(); i++) {
            MultipartFile arquivo = listaFotos.get(i);
            String base = "aluno/" + aluno.getId() + "/" + UUID.randomUUID();

            FotoAluno foto = new FotoAluno();
            foto.setObjectKey(enviarArquivo(arquivo, base, keysEnviadas));
            if (!listaThumbs.isEmpty()) {
                foto.setThumbKey(enviarArquivo(listaThumbs.get(i), base + "_thumb", keysEnviadas));
            }
            foto.setSizeBytes((int) arquivo.getSize());
            if (dados.fotos() != null && i < dados.fotos().size() && dados.fotos().get(i) != null) {
                foto.setWidth(dados.fotos().get(i).width());
                foto.setHeight(dados.fotos().get(i).height());
            }
            registro.adicionarFoto(foto);
        }

        return converter(registroRepository.saveAndFlush(registro));
    }

    @Transactional(readOnly = true)
    public List<RegistroProgressoResponse> listarMeusRegistros(String emailAluno) {
        Aluno aluno = buscarAlunoPorEmail(emailAluno);
        return listarPorAluno(aluno.getId());
    }

    /** Lista os registros de um aluno; permitido apenas ao professor vinculado a ele. */
    @Transactional(readOnly = true)
    public List<RegistroProgressoResponse> listarRegistrosDoAluno(String emailProfessor, Long alunoId) {
        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno não encontrado"));
        if (!isProfessorDoAluno(aluno, emailProfessor)) {
            throw new ResourceNotFoundException("Aluno não encontrado");
        }
        return listarPorAluno(aluno.getId());
    }

    /**
     * Abre a foto (ou a miniatura) para download, se o solicitante for o próprio aluno
     * ou o professor vinculado. Para quem não tem acesso, a foto "não existe" (404).
     */
    @Transactional(readOnly = true)
    public FotoStorageService.ObjetoArmazenado abrirFoto(String emailSolicitante, Long idFoto, boolean miniatura) {
        FotoAluno foto = fotoRepository.findById(idFoto)
                .orElseThrow(() -> new ResourceNotFoundException("Foto não encontrada"));
        Aluno aluno = foto.getAluno();
        if (aluno == null || !(isDonoDoRegistro(aluno, emailSolicitante) || isProfessorDoAluno(aluno, emailSolicitante))) {
            throw new ResourceNotFoundException("Foto não encontrada");
        }

        String key = miniatura && foto.getThumbKey() != null ? foto.getThumbKey() : foto.getObjectKey();
        FotoStorageService.ObjetoArmazenado objeto = storage.abrir(key);
        if (objeto.contentType() == null || objeto.contentType().isBlank()) {
            return new FotoStorageService.ObjetoArmazenado(objeto.conteudo(), contentTypePorKey(key), objeto.tamanho());
        }
        return objeto;
    }

    @Transactional
    public void excluirRegistro(String emailAluno, Long registroId) {
        Aluno aluno = buscarAlunoPorEmail(emailAluno);
        RegistroProgresso registro = registroRepository.findByIdAndAlunoId(registroId, aluno.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Registro de progresso não encontrado"));

        List<String> keys = new ArrayList<>();
        for (FotoAluno foto : registro.getFotos()) {
            keys.add(foto.getObjectKey());
            keys.add(foto.getThumbKey());
        }
        registroRepository.delete(registro);

        // Só apaga os arquivos depois que a exclusão no banco for confirmada.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.removerSilenciosamente(keys);
            }
        });
    }

    // ----------------------------------------------------------------------------------

    private List<RegistroProgressoResponse> listarPorAluno(Long alunoId) {
        return registroRepository.findByAlunoIdOrderByDataRegistroDescIdDesc(alunoId).stream()
                .map(this::converter)
                .toList();
    }

    private void validarEntrada(CriarRegistroProgressoRequest dados, List<MultipartFile> fotos, List<MultipartFile> thumbs) {
        if (dados == null) {
            throw new IllegalArgumentException("Os dados do registro são obrigatórios");
        }
        boolean semMedidas = dados.pesoKg() == null && dados.percentualGordura() == null
                && dados.cinturaCm() == null && dados.bracoCm() == null;
        if (semMedidas && fotos.isEmpty()) {
            throw new IllegalArgumentException("Informe ao menos uma medida ou uma foto");
        }
        if (fotos.size() > MAX_FOTOS_POR_REGISTRO) {
            throw new IllegalArgumentException("Envie no máximo " + MAX_FOTOS_POR_REGISTRO + " fotos por registro");
        }
        if (!thumbs.isEmpty() && thumbs.size() != fotos.size()) {
            throw new IllegalArgumentException("Envie uma miniatura para cada foto (ou nenhuma)");
        }
        for (MultipartFile arquivo : fotos) {
            validarImagem(arquivo);
        }
        for (MultipartFile arquivo : thumbs) {
            validarImagem(arquivo);
        }
    }

    /** Confere o Content-Type declarado e a assinatura real do arquivo (magic bytes). */
    private void validarImagem(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException("Arquivo de foto vazio");
        }
        String contentType = arquivo.getContentType();
        if (contentType == null || !EXTENSOES.containsKey(contentType)) {
            throw new IllegalArgumentException("Formato de imagem não suportado (use JPEG, PNG ou WEBP)");
        }
        String detectado;
        try (InputStream in = arquivo.getInputStream()) {
            detectado = detectarTipoImagem(in.readNBytes(12));
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler o arquivo enviado");
        }
        if (!contentType.equals(detectado)) {
            throw new IllegalArgumentException("O conteúdo do arquivo não corresponde a uma imagem " + contentType);
        }
    }

    static String detectarTipoImagem(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') {
            return "image/png";
        }
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private String enviarArquivo(MultipartFile arquivo, String keyBase, List<String> keysEnviadas) {
        String contentType = arquivo.getContentType();
        String key = keyBase + "." + EXTENSOES.get(contentType);
        try (InputStream in = arquivo.getInputStream()) {
            storage.enviar(key, in, arquivo.getSize(), contentType);
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler o arquivo enviado");
        }
        keysEnviadas.add(key);
        return key;
    }

    private static String contentTypePorKey(String key) {
        return EXTENSOES.entrySet().stream()
                .filter(e -> key.endsWith("." + e.getValue()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
    }

    private Aluno buscarAlunoPorEmail(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        return alunoRepository.findByUsuarioId(usuario.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de aluno não encontrado"));
    }

    private static boolean isDonoDoRegistro(Aluno aluno, String email) {
        return aluno.getUsuario() != null && email.equalsIgnoreCase(aluno.getUsuario().getEmail());
    }

    private static boolean isProfessorDoAluno(Aluno aluno, String email) {
        Professor professor = aluno.getProfessor();
        return professor != null && professor.getUsuario() != null
                && email.equalsIgnoreCase(professor.getUsuario().getEmail());
    }

    private RegistroProgressoResponse converter(RegistroProgresso r) {
        List<RegistroProgressoResponse.Foto> fotos = r.getFotos().stream()
                .map(f -> new RegistroProgressoResponse.Foto(
                        f.getIdFoto(), f.getWidth(), f.getHeight(), f.getSizeBytes(),
                        f.getThumbKey() != null, f.getCreatedAt()))
                .toList();
        return new RegistroProgressoResponse(
                r.getId(), r.getAluno().getId(), r.getDataRegistro(), r.getPesoKg(),
                r.getPercentualGordura(), r.getCinturaCm(), r.getBracoCm(), r.getObservacao(),
                r.getCriadoEm(), fotos);
    }
}
