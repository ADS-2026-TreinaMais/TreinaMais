package com.pucgo.edu.treinamais.localModel;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro de progresso informado pelo aluno (medidas corporais).
 * As fotos do registro ficam em {@link FotoAluno} (metadados) e no Silo (arquivos).
 */
@Entity
@Table(name = "registros_progresso")
public class RegistroProgresso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @Column(name = "data_registro", nullable = false)
    private LocalDate dataRegistro;

    @Column(name = "peso_kg", precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(name = "percentual_gordura", precision = 4, scale = 1)
    private BigDecimal percentualGordura;

    @Column(name = "cintura_cm", precision = 5, scale = 2)
    private BigDecimal cinturaCm;

    @Column(name = "braco_cm", precision = 5, scale = 2)
    private BigDecimal bracoCm;

    @Column(length = 500)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @OneToMany(mappedBy = "registro", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idFoto ASC")
    private List<FotoAluno> fotos = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.criadoEm = LocalDateTime.now();
        if (this.dataRegistro == null) {
            this.dataRegistro = LocalDate.now();
        }
    }

    public RegistroProgresso() {
    }

    public void adicionarFoto(FotoAluno foto) {
        foto.setRegistro(this);
        foto.setAluno(this.aluno);
        this.fotos.add(foto);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public LocalDate getDataRegistro() {
        return dataRegistro;
    }

    public void setDataRegistro(LocalDate dataRegistro) {
        this.dataRegistro = dataRegistro;
    }

    public BigDecimal getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(BigDecimal pesoKg) {
        this.pesoKg = pesoKg;
    }

    public BigDecimal getPercentualGordura() {
        return percentualGordura;
    }

    public void setPercentualGordura(BigDecimal percentualGordura) {
        this.percentualGordura = percentualGordura;
    }

    public BigDecimal getCinturaCm() {
        return cinturaCm;
    }

    public void setCinturaCm(BigDecimal cinturaCm) {
        this.cinturaCm = cinturaCm;
    }

    public BigDecimal getBracoCm() {
        return bracoCm;
    }

    public void setBracoCm(BigDecimal bracoCm) {
        this.bracoCm = bracoCm;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public List<FotoAluno> getFotos() {
        return fotos;
    }

    public void setFotos(List<FotoAluno> fotos) {
        this.fotos = fotos;
    }
}
