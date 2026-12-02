package pucgoedu.treinamais.network;

import pucgoedu.treinamais.network.dto.AlunoResponseDto;
import pucgoedu.treinamais.network.dto.AtualizarTreinoRequestDto;
import pucgoedu.treinamais.network.dto.AuthResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoExercicioPageResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoExercicioResponseDto;
import pucgoedu.treinamais.network.dto.CatalogoFiltrosResponseDto;
import pucgoedu.treinamais.network.dto.CriarTreinoRequestDto;
import pucgoedu.treinamais.network.dto.LoginRequestDto;
import pucgoedu.treinamais.network.dto.MessageResponseDto;
import pucgoedu.treinamais.network.dto.ProfessorMetricasResponseDto;
import pucgoedu.treinamais.network.dto.ProfessorResponseDto;
import pucgoedu.treinamais.network.dto.RegisterRequestDto;
import pucgoedu.treinamais.network.dto.RegistroProgressoResponseDto;
import pucgoedu.treinamais.network.dto.TreinoResponseDto;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Streaming;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface AuthApiService {

    @POST("api/auth/login")
    Call<AuthResponseDto> login(@Body LoginRequestDto request);

    @POST("api/auth/register")
    Call<MessageResponseDto> register(@Body RegisterRequestDto request);

    @POST("api/auth/refresh")
    Call<AuthResponseDto> refreshToken(@Header("Authorization") String token);

    @POST("api/auth/logout")
    Call<MessageResponseDto> logout(@Header("Authorization") String token);

    @GET("api/auth/me")
    Call<Map<String, String>> getCurrentUser();

    @GET("api/alunos")
    Call<List<AlunoResponseDto>> getAlunos();

    @GET("api/alunos/me")
    Call<AlunoResponseDto> getMeuPerfilAluno();

    @PUT("api/alunos/me/professor/{professorId}")
    Call<AlunoResponseDto> escolherProfessor(@Path("professorId") Long professorId);

    @DELETE("api/alunos/me/professor")
    Call<AlunoResponseDto> removerMeuProfessor();

    @GET("api/professores/{id}")
    Call<ProfessorResponseDto> getProfessorPorId(@Path("id") Long id);

    @GET("api/professores/me/metricas")
    Call<ProfessorMetricasResponseDto> getMetricasProfessor();

    @GET("api/professores")
    Call<List<ProfessorResponseDto>> getProfessores(@Query("limit") Integer limit);

    @GET("api/treinos")
    Call<List<TreinoResponseDto>> getTreinos();

    @POST("api/treinos")
    Call<TreinoResponseDto> criarTreino(@Body CriarTreinoRequestDto request);

    @PUT("api/treinos/{id}")
    Call<TreinoResponseDto> atualizarTreino(@Path("id") Long id, @Body AtualizarTreinoRequestDto request);

    @GET("api/treinos/{id}")
    Call<TreinoResponseDto> getTreinoPorId(@Path("id") Long id);

    @POST("api/treinos/{treinoId}/alunos/{alunoId}")
    Call<MessageResponseDto> associarAlunoAoTreino(
            @Path("treinoId") Long treinoId,
            @Path("alunoId") Long alunoId
    );

    @DELETE("api/treinos/{treinoId}/alunos/{alunoId}")
    Call<MessageResponseDto> desassociarAlunoDoTreino(
            @Path("treinoId") Long treinoId,
            @Path("alunoId") Long alunoId
    );

    /**
     * Registro de progresso (multipart): "dados" é o JSON com as medidas;
     * "fotos" e "thumbs" são as imagens e suas miniaturas, na mesma ordem.
     */
    @Multipart
    @POST("api/progresso/me")
    Call<RegistroProgressoResponseDto> criarRegistroProgresso(
            @Part("dados") RequestBody dados,
            @Part List<MultipartBody.Part> fotos,
            @Part List<MultipartBody.Part> thumbs
    );

    /** Registros do aluno logado, do mais recente ao mais antigo (sem os bytes das fotos). */
    @GET("api/progresso/me")
    Call<List<RegistroProgressoResponseDto>> listarMeusRegistrosProgresso();

    /** Registros de um aluno vinculado ao professor logado (somente leitura). */
    @GET("api/progresso/alunos/{alunoId}")
    Call<List<RegistroProgressoResponseDto>> listarRegistrosProgressoDoAluno(@Path("alunoId") Long alunoId);

    /** Imagem (JPEG/PNG/WEBP) de uma foto de progresso. */
    @Streaming
    @GET("api/progresso/fotos/{idFoto}")
    Call<ResponseBody> baixarFotoProgresso(@Path("idFoto") Long idFoto);

    @GET("api/catalogo/exercicios")
    Call<CatalogoExercicioPageResponseDto> buscarCatalogoExercicios(
            @Query("nome") String nome,
            @Query("bodyPart") String bodyPart,
            @Query("muscle") String muscle,
            @Query("equipment") String equipment,
            @Query("limit") Integer limit,
            @Query("after") String after,
            @Query("somenteCache") Boolean somenteCache
    );

    @GET("api/catalogo/exercicios/{externalId}")
    Call<CatalogoExercicioResponseDto> buscarExercicioCatalogoPorId(@Path("externalId") String externalId);

    @GET("api/catalogo/filtros")
    Call<CatalogoFiltrosResponseDto> obterFiltrosCatalogo();

}
