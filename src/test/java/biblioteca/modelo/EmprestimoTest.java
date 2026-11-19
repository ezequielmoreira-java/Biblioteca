package biblioteca.modelo;


import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EmprestimoTest {
    private static final LocalDate DATAEMPRESTIMO = LocalDate.of(2026, 11, 12);
    private static final LocalDate DEVOLUCAO_ANTES_DO_EMPRESTIMO = LocalDate.of(2026, 11, 10);
    private static final LocalDate DATAPREVISTADEVOLUCAO = LocalDate.of(2026, 11, 12);
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 15);




    @Test
    void deveRetornaNullnoConstrutorParaDatas() {
        Usuario ana = new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1));
        Livro livro = new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Emprestimo(1, livro, ana, null, null)
        );
        assertTrue(e.getMessage().contains("Devolução invalida"));
    }


    @Test
    void deveRetornaEstaAtivoIgualaFalsoERetornaDataDevolucao() {
        Usuario ana = new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1));
        Livro livro = new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954);
        Emprestimo emprestimo = new Emprestimo(1, livro, ana, DATAEMPRESTIMO, DATAPREVISTADEVOLUCAO);

        emprestimo.registrarDevolucao(HOJE);
        assertFalse(emprestimo.estaAtivo());
        assertEquals(Optional.of(HOJE), emprestimo.getDataDevolucao());

    }


    @Test
    void deveBloquearDataDevolucaoAntesDataEmprestimo() {
        Usuario ana = new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1));
        Livro livro = new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954);
        Emprestimo emprestimo = new Emprestimo(1, livro, ana, DATAEMPRESTIMO, DATAPREVISTADEVOLUCAO);

        IllegalArgumentException e =assertThrows(IllegalArgumentException.class, () ->  emprestimo.registrarDevolucao(DEVOLUCAO_ANTES_DO_EMPRESTIMO)
);
        assertTrue(e.getMessage().contains("emprestimo"));
    }


    @Test
    void deveBloquearDevolverDuasVezes() {
        Usuario ana = new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1));
        Livro livro = new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954);
        Emprestimo emprestimo = new Emprestimo(1, livro, ana, DATAEMPRESTIMO, DATAPREVISTADEVOLUCAO);
        emprestimo.registrarDevolucao(HOJE);
        IllegalStateException e =assertThrows(IllegalStateException.class, () ->  emprestimo.registrarDevolucao(HOJE));
        assertTrue(e.getMessage().contains("já existe"));



    }



}