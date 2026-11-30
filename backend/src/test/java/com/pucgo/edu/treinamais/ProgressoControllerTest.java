package com.pucgo.edu.treinamais;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pucgo.edu.treinamais.dto.request.LoginRequest;
import com.pucgo.edu.treinamais.dto.request.RegisterRequest;
import com.pucgo.edu.treinamais.localModel.FotoAluno;
import com.pucgo.edu.treinamais.localModel.TipoUsuario;
import com.pucgo.edu.treinamais.repository.AlunoRepository;
import com.pucgo.edu.treinamais.repository.FotoAlunoRepository;
import com.pucgo.edu.treinamais.repository.ProfessorRepository;
import com.pucgo.edu.treinamais.repository.RegistroProgressoRepository;
import com.pucgo.edu.treinamais.repository.SessaoRepository;
import com.pucgo.edu.treinamais.repository.UsuarioRepository;
import com.pucgo.edu.treinamais.service.FotoStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ProgressoControllerTest {

    /** Cabeçalho WEBP mínimo (RIFF....WEBP) seguido de bytes quaisquer. */
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 1, 2, 3, 4};

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private SessaoRepository sessaoRepository;
    @Autowired private RegistroProgressoRepository registroRepository;
    @Autowired private FotoAlunoRepository fotoRepository;

    @MockBean
    private FotoStorageService storage;

    private String tokenAluno;
    private String tokenProfessor;
    private String tokenOutroAluno;

    @BeforeEach
    void setUp() throws Exception {
        limparBanco();

        RegisterRequest prof = new RegisterRequest("Prof. Ana", "ana.prof@teste.com", "senha123", TipoUsuario.PROFESSOR);
        prof.setCref("999999-G/GO");
        registrar(prof);
        Long professorId = professorRepository.findAll().get(0).getId();

        RegisterRequest aluno = new RegisterRequest("Bruno", "bruno@teste.com", "senha123", TipoUsuario.ALUNO);
        aluno.setProfessorId(professorId);
        registrar(aluno);
        registrar(new RegisterRequest("Carla", "carla@teste.com", "senha123", TipoUsuario.ALUNO));

        tokenProfessor = login("ana.prof@teste.com");
        tokenAluno = login("bruno@teste.com");
        tokenOutroAluno = login("carla@teste.com");
    }

    @AfterEach
    void tearDown() {
        limparBanco();
    }

    @Test
    @DisplayName("Aluno cria registro com medidas e foto: arquivos vão para o storage e só metadados para o banco")
    void deveCriarRegistroComFoto() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":80.5,\"cinturaCm\":88,\"fotos\":[{\"width\":1280,\"height\":960}]}"))
                        .file(new MockMultipartFile("fotos", "frente.webp", "image/webp", WEBP))
                        .file(new MockMultipartFile("thumbs", "frente_t.webp", "image/webp", WEBP))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pesoKg").value(80.5))
                .andExpect(jsonPath("$.fotos.length()").value(1))
                .andExpect(jsonPath("$.fotos[0].width").value(1280))
                .andExpect(jsonPath("$.fotos[0].possuiThumb").value(true))
                .andReturn();

        ArgumentCaptor<String> keys = ArgumentCaptor.forClass(String.class);
        verify(storage, times(2)).enviar(keys.capture(), any(), eq((long) WEBP.length), eq("image/webp"));
        assertTrue(keys.getAllValues().get(0).matches("aluno/\\d+/[0-9a-f-]{36}\\.webp"));
        assertTrue(keys.getAllValues().get(1).endsWith("_thumb.webp"));

        FotoAluno foto = fotoRepository.findAll().get(0);
        assertEquals(keys.getAllValues().get(0), foto.getObjectKey());
        assertEquals(WEBP.length, foto.getSizeBytes());

        mockMvc.perform(get("/api/progresso/me").header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idDoRegistro(result)));
    }

    @Test
    @DisplayName("Foto só pode ser baixada pelo próprio aluno ou pelo professor vinculado")
    void deveControlarAcessoAFoto() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":75}"))
                        .file(new MockMultipartFile("fotos", "f.webp", "image/webp", WEBP))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isCreated())
                .andReturn();
        long idFoto = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("fotos").get(0).get("idFoto").asLong();

        when(storage.abrir(anyString())).thenAnswer(inv ->
                new FotoStorageService.ObjetoArmazenado(new ByteArrayInputStream(WEBP), "image/webp", WEBP.length));

        for (String token : List.of(tokenAluno, tokenProfessor)) {
            mockMvc.perform(get("/api/progresso/fotos/" + idFoto)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "max-age=86400, private"))
                    .andExpect(content().contentType("image/webp"))
                    .andExpect(content().bytes(WEBP));
        }

        mockMvc.perform(get("/api/progresso/fotos/" + idFoto).header("Authorization", "Bearer " + tokenOutroAluno))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/progresso/alunos/" + alunoIdDe("bruno@teste.com"))
                        .header("Authorization", "Bearer " + tokenProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Arquivo que não é imagem é recusado e nada é salvo")
    void deveRecusarArquivoQueNaoEImagem() throws Exception {
        mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":75}"))
                        .file(new MockMultipartFile("fotos", "x.jpg", "image/jpeg", "nao sou imagem".getBytes()))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isBadRequest());

        verify(storage, never()).enviar(any(), any(), anyLong(), any());
        assertEquals(0, registroRepository.count());
    }

    @Test
    @DisplayName("Medidas fora da faixa válida retornam 400")
    void deveValidarMedidas() throws Exception {
        mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":5}"))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.pesoKg").exists());
    }

    @Test
    @DisplayName("Se o banco falhar após o upload, os objetos enviados ao storage são removidos")
    void deveRemoverObjetosQuandoTransacaoFalha() throws Exception {
        doThrow(new com.pucgo.edu.treinamais.exception.ExternalApiException("Silo fora do ar"))
                .when(storage).enviar(contains("_thumb"), any(), anyLong(), any());

        mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":75}"))
                        .file(new MockMultipartFile("fotos", "f.webp", "image/webp", WEBP))
                        .file(new MockMultipartFile("thumbs", "t.webp", "image/webp", WEBP))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isServiceUnavailable());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> removidas = ArgumentCaptor.forClass(Collection.class);
        verify(storage).removerSilenciosamente(removidas.capture());
        assertEquals(1, removidas.getValue().size(), "A foto principal já enviada deve ser removida");
        assertEquals(0, registroRepository.count());
    }

    @Test
    @DisplayName("Excluir registro apaga os metadados e depois os arquivos no storage")
    void deveExcluirRegistro() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/progresso/me")
                        .file(dados("{\"pesoKg\":75}"))
                        .file(new MockMultipartFile("fotos", "f.webp", "image/webp", WEBP))
                        .header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isCreated())
                .andReturn();
        long id = idDoRegistro(result);

        mockMvc.perform(delete("/api/progresso/me/" + id).header("Authorization", "Bearer " + tokenOutroAluno))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/progresso/me/" + id).header("Authorization", "Bearer " + tokenAluno))
                .andExpect(status().isNoContent());

        assertEquals(0, registroRepository.count());
        assertEquals(0, fotoRepository.count());
        verify(storage).removerSilenciosamente(argThat(c -> c.stream().anyMatch(k -> k != null && k.endsWith(".webp"))));
    }

    @Test
    @DisplayName("Sem token não há acesso")
    void deveExigirAutenticacao() throws Exception {
        mockMvc.perform(get("/api/progresso/me"))
                .andExpect(result -> assertTrue(
                        result.getResponse().getStatus() == 401 || result.getResponse().getStatus() == 403));
    }

    // ----------------------------------------------------------------------------------

    private void limparBanco() {
        fotoRepository.deleteAll();
        registroRepository.deleteAll();
        sessaoRepository.deleteAll();
        alunoRepository.deleteAll();
        professorRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    private static MockMultipartFile dados(String json) {
        return new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes());
    }

    private void registrar(RegisterRequest req) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    private String login(String email) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "senha123"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private long idDoRegistro(MvcResult r) throws Exception {
        JsonNode json = objectMapper.readTree(r.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long alunoIdDe(String email) {
        Long usuarioId = usuarioRepository.findByEmail(email).orElseThrow().getId();
        return alunoRepository.findByUsuarioId(usuarioId).orElseThrow().getId();
    }
}
