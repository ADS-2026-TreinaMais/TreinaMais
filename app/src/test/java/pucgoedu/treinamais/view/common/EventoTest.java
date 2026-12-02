package pucgoedu.treinamais.view.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EventoTest {

    @Test
    public void conteudoEhEntregueUmaUnicaVez() {
        Evento<String> evento = new Evento<>("Treino atribuído ao aluno.");

        assertEquals("Treino atribuído ao aluno.", evento.consumir());
        // Ex.: a tela foi recriada e o LiveData reentregou o mesmo evento.
        assertNull(evento.consumir());
        assertNull(evento.consumir());
    }
}
