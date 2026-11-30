package com.pucgo.edu.treinamais.controller;

import com.pucgo.edu.treinamais.dto.request.CriarRegistroProgressoRequest;
import com.pucgo.edu.treinamais.dto.response.RegistroProgressoResponse;
import com.pucgo.edu.treinamais.service.FotoStorageService;
import com.pucgo.edu.treinamais.service.ProgressoService;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fotos de progresso e medidas do aluno.
 * Os arquivos ficam no Silo e são servidos por este controller após a checagem de acesso.
 */
@RestController
@RequestMapping("/api/progresso")
public class ProgressoController {

    private final ProgressoService progressoService;

    public ProgressoController(ProgressoService progressoService) {
        this.progressoService = progressoService;
    }

    /**
     * Cria um registro (multipart):
     * - "dados": JSON (Content-Type application/json) com as medidas e os metadados das fotos;
     * - "fotos": 0..4 imagens (JPEG/PNG/WEBP);
     * - "thumbs": miniaturas opcionais, uma para cada foto, na mesma ordem.
     */
    @PostMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<RegistroProgressoResponse> criarRegistro(
            @Valid @RequestPart("dados") CriarRegistroProgressoRequest dados,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos,
            @RequestPart(value = "thumbs", required = false) List<MultipartFile> thumbs,
            @AuthenticationPrincipal UserDetails userDetails) {
        RegistroProgressoResponse registro =
                progressoService.criarRegistro(userDetails.getUsername(), dados, fotos, thumbs);
        return ResponseEntity.status(HttpStatus.CREATED).body(registro);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<List<RegistroProgressoResponse>> listarMeusRegistros(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(progressoService.listarMeusRegistros(userDetails.getUsername()));
    }

    @GetMapping("/alunos/{alunoId}")
    @PreAuthorize("hasRole('PROFESSOR')")
    public ResponseEntity<List<RegistroProgressoResponse>> listarRegistrosDoAluno(
            @PathVariable Long alunoId,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(progressoService.listarRegistrosDoAluno(userDetails.getUsername(), alunoId));
    }

    @DeleteMapping("/me/{registroId}")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<Void> excluirRegistro(
            @PathVariable Long registroId,
            @AuthenticationPrincipal UserDetails userDetails) {
        progressoService.excluirRegistro(userDetails.getUsername(), registroId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/fotos/{idFoto}")
    public ResponseEntity<InputStreamResource> baixarFoto(
            @PathVariable Long idFoto,
            @AuthenticationPrincipal UserDetails userDetails) {
        return servir(progressoService.abrirFoto(userDetails.getUsername(), idFoto, false));
    }

    @GetMapping("/fotos/{idFoto}/thumb")
    public ResponseEntity<InputStreamResource> baixarMiniatura(
            @PathVariable Long idFoto,
            @AuthenticationPrincipal UserDetails userDetails) {
        return servir(progressoService.abrirFoto(userDetails.getUsername(), idFoto, true));
    }

    private ResponseEntity<InputStreamResource> servir(FotoStorageService.ObjetoArmazenado objeto) {
        // Resposta síncrona (sem dispatch assíncrono), para manter o contexto de segurança do JWT.
        // O Spring fecha o stream do Silo depois de copiá-lo para a resposta.
        ResponseEntity.BodyBuilder resposta = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(objeto.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate());
        if (objeto.tamanho() >= 0) {
            resposta.contentLength(objeto.tamanho());
        }
        return resposta.body(new InputStreamResource(objeto.conteudo()));
    }
}
