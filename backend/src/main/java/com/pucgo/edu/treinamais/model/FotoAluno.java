package com.pucgo.edu.treinamais.localModel;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/**
 * Metadados de uma foto de progresso do aluno.
 * O arquivo em si (e sua miniatura) fica no Silo, referenciado por {@code objectKey}/{@code thumbKey}.
 */
@Entity
@Table(name = "fotosaluno")
public class FotoAluno {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "fotosaluno_seq")
    @SequenceGenerator(name = "fotosaluno_seq", sequenceName = "fotosaluno_idfoto_seq", allocationSize = 1)
    @Column(name = "idfoto")
    private Long idFoto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idaluno")
    private Aluno aluno;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registro_id")
    private RegistroProgresso registro;

    @Column(name = "object_key", nullable = false, unique = true, columnDefinition = "TEXT")
    private String objectKey;

    @Column(name = "thumb_key", columnDefinition = "TEXT")
    private String thumbKey;

    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;

    @Column(name = "size_bytes")
    private Integer sizeBytes;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = OffsetDateTime.now();
        }
    }

    public FotoAluno() {
    }

    public Long getIdFoto() {
        return idFoto;
    }

    public void setIdFoto(Long idFoto) {
        this.idFoto = idFoto;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public RegistroProgresso getRegistro() {
        return registro;
    }

    public void setRegistro(RegistroProgresso registro) {
        this.registro = registro;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public String getThumbKey() {
        return thumbKey;
    }

    public void setThumbKey(String thumbKey) {
        this.thumbKey = thumbKey;
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    public Integer getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Integer sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
