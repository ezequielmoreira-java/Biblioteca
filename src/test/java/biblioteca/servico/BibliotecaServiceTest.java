package biblioteca.servico;

import biblioteca.excecao.*;
import biblioteca.modelo.*;
import biblioteca.repositorio.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BibliotecaServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 12);

    private static final LocalDate DATA_MES_PASSADO = HOJE.minusMonths(1);
    private static final LocalDate DATA_DOIS_MESES_ATRAS = HOJE.minusMonths(2);
    private static final LocalDate DATA_TRES_MESES_ATRAS = HOJE.minusMonths(3);

    private static final LocalDate DATA_EMPRESTIMO_ATRASADO = HOJE.minusDays(20);
    private static final LocalDate DATA_EMPRESTIMO_NO_PRAZO = HOJE.minusDays(5);
    private static final LocalDate DATA_DEVOLUCAO_NO_PRAZO = HOJE.minusDays(10);
    private static final LocalDate DATA_DEVOLUCAO_ATRASADA = HOJE.minusDays(2);

    private Repositorio<Livro, Integer> livros;
    private Repositorio<Usuario, Integer> usuarios;
    private Repositorio<Emprestimo, Integer> emprestimos;
    private BibliotecaService servico;

    @BeforeEach
    void preparar() {
        livros = new RepositorioEmMemoria<>(Livro::id);
        usuarios = new RepositorioEmMemoria<>(Usuario::getId);
        emprestimos = new RepositorioEmMemoria<>(Emprestimo::getId);
        servico = new BibliotecaService(emprestimos, livros, usuarios);
    }


    @Test
    void deveFalharQuandoLivroNaoExiste(){
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1)));
        assertThrows(EntidadeNaoEncontradaException.class,
                () -> servico.emprestarLivro(99, 1, HOJE));
    }


    @Test
    void deveFalharQuandoUmUsuarioNaoExiste(){
        livros.salvar(new Livro(10,"Senhor dos Aneis","J. R. R. Tolkien",1954));
        assertThrows(EntidadeNaoEncontradaException.class,
                () -> servico.emprestarLivro(10, 1, HOJE));
    }
    @Test
    void deveBloquearUsuarioComMultaPendente(){
        Usuario ana = new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1));
        ana.registarMulta(15);
        usuarios.salvar(ana);
        livros.salvar(new Livro(10,"Senhor dos Aneis","J. R. R. Tolkien ",1954));

        UsuarioBloqueadoException e = assertThrows(UsuarioBloqueadoException.class,
                () -> servico.emprestarLivro(10, 1, HOJE));
        assertTrue(e.getMessage().contains("multa"));


       assertThrows( UsuarioBloqueadoException.class,
               () -> servico.emprestarLivro(10, 1, HOJE));
    }
    @Test
    void deveBloquearUsuarioQueFaz12AnosAmanha() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(12).plusDays(1));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));

        UsuarioBloqueadoException e = assertThrows(UsuarioBloqueadoException.class,
                () -> servico.emprestarLivro(10, 1, HOJE));

        assertTrue(e.getMessage().contains("Idade"));
        assertTrue(emprestimos.listarTodos().isEmpty());
    }

    @Test
    void devePermitirUsuarioQueFaz12AnosHoje() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(12));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));

        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
    }

    @Test
    void devePermitirUsuarioQueFez12AnosOntem() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(12).minusDays(1));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));

        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
    }
    @Test
    void deveBloquearUsuarioCom3EmprestivosAtivos(){
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com",LocalDate.of(2000, 1, 1));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));
        livros.salvar(new Livro(11, "1984", "George Orwell", 1949));
        livros.salvar(new Livro(12, "Duna", "Frank Herbert", 1965));
        livros.salvar(new Livro(13, "O Hobbit", "J. R. R. Tolkien", 1937));

        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
        assertDoesNotThrow(() -> servico.emprestarLivro(11, 1, HOJE));
        assertDoesNotThrow(() -> servico.emprestarLivro(12, 1, HOJE));

        UsuarioBloqueadoException e = assertThrows(UsuarioBloqueadoException.class,
                () -> servico.emprestarLivro(13, 1, HOJE));
        assertTrue(e.getMessage().contains("limite"));
        assertEquals(3, emprestimos.listarTodos().size());


    }
    @Test
    void devePermitirTerceiroEmprestimoQuandoTemDoisAtivos() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", LocalDate.of(2000, 1, 1));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));
        livros.salvar(new Livro(11, "1984", "George Orwell", 1949));
        livros.salvar(new Livro(12, "Duna", "Frank Herbert", 1965));

        // Faz 2 empréstimos
        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
        assertDoesNotThrow(() -> servico.emprestarLivro(11, 1, HOJE));

        // O 3º empréstimo deve ser permitido porque só tem 2 ativos no momento
        assertDoesNotThrow(() -> servico.emprestarLivro(12, 1, HOJE));
    }



    @Test
    void naoDeveAfetarPrimeiroUsuarioAoEmprestarParaOutro() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", LocalDate.of(2000, 1, 1));
        Usuario ana = new Usuario(2, "Ana", "ana@mail.com", LocalDate.of(2001, 5, 10));
        usuarios.salvar(caio);
        usuarios.salvar(ana);

        livros.salvar(new Livro(10, "Livro A", "Autor A", 2000));
        livros.salvar(new Livro(11, "Livro B", "Autor B", 2001));
        livros.salvar(new Livro(12, "Livro C", "Autor C", 2002));
        livros.salvar(new Livro(13, "Livro D", "Autor D", 2003));

        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE)); // ID 1 = Caio
        assertDoesNotThrow(() -> servico.emprestarLivro(11, 1, HOJE));
        assertDoesNotThrow(() -> servico.emprestarLivro(12, 1, HOJE));

        assertDoesNotThrow(() -> servico.emprestarLivro(13, 2, HOJE));
    }

    @Test
    void deveDevolverLivro(){
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(12));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));
        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));

        Emprestimo emprestimo = emprestimos.listarTodos().getFirst();

        assertDoesNotThrow(() -> servico.devolverLivro(emprestimo.getId(), HOJE));
        assertTrue(emprestimo.getDataDevolucao().isPresent());
        assertFalse(emprestimo.estaAtivo());

        //  ficou disponível novamente após a devolução ?
        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
    }

    @Test
    void deveBloquearUsuarioQueDevolveLivroJaDevolvido(){
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(12));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));
        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));

        Emprestimo emprestimo = emprestimos.listarTodos().getFirst();

        assertDoesNotThrow(() -> servico.devolverLivro(emprestimo.getId(), HOJE));



        DevolucaoRepetidaException e = assertThrows(DevolucaoRepetidaException.class,
                () -> servico.devolverLivro(1,HOJE));
        assertTrue(e.getMessage().contains("devolvido"));

    }



    @Test
    void deveRegistrarMultaQuandoDevolverComAtraso() {
        Usuario caio = new Usuario(1, "Caio", "caio@mail.com", HOJE.minusYears(20));
        usuarios.salvar(caio);
        livros.salvar(new Livro(10, "Senhor dos Aneis", "J. R. R. Tolkien", 1954));

        assertDoesNotThrow(() -> servico.emprestarLivro(10, 1, HOJE));
        // Prazo é 14 dias e ta  devolvendo com 16 dias
        assertDoesNotThrow(() -> servico.devolverLivro(1, HOJE.plusDays(16)));

        assertTrue(caio.isMultaPendente());
    }

    // --- Relatorios ---

    @Test
    void deveRetornarApenasEmprestimosAtrasadosNaoDevolvidos() throws Exception {
        LocalDate nascimento = LocalDate.of(2000, 1, 1);
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", nascimento));
        usuarios.salvar(new Usuario(2, "Bruno", "bruno@mail.com", nascimento));
        usuarios.salvar(new Usuario(3, "Carla", "carla@mail.com", nascimento));

        livros.salvar(new Livro(10, "Livro A", "Autor A", 2000));
        livros.salvar(new Livro(11, "Livro B", "Autor B", 2001));
        livros.salvar(new Livro(12, "Livro C", "Autor C", 2002));

        LocalDate base = LocalDate.of(2026, 5, 1);
        LocalDate hojeTeste = LocalDate.of(2026, 5, 20);

        servico.emprestarLivro(10, 1, base);
        servico.emprestarLivro(11, 2, LocalDate.of(2026, 5, 10));
        servico.emprestarLivro(12, 3, base);

        servico.devolverLivro(3, LocalDate.of(2026, 5, 18));

        List<Emprestimo> atrasados = servico.emprestimosAtrasados(hojeTeste);

        assertEquals(1, atrasados.size());
        assertEquals(10, atrasados.getFirst().getLivro().id());
    }

    @Test
    void deveRetornarTopTresLivrosMaisEmprestadosDesempatandoPorTitulo() throws Exception {
        LocalDate nascimento = LocalDate.of(2000, 1, 1);
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", nascimento));
        usuarios.salvar(new Usuario(2, "Bruno", "bruno@mail.com", nascimento));

        Livro livro1 = new Livro(10, "Java Efetivo", "Joshua Bloch", 2018);
        Livro livro2 = new Livro(11, "Clean Code", "Robert C. Martin", 2008);
        Livro livro3 = new Livro(12, "Algoritmos", "Thomas Cormen", 2009);
        Livro livro4 = new Livro(13, "Domain-Driven Design", "Eric Evans", 2003);

        livros.salvar(livro1);
        livros.salvar(livro2);
        livros.salvar(livro3);
        livros.salvar(livro4);

        servico.emprestarLivro(10, 1, LocalDate.of(2026, 1, 1));
        servico.devolverLivro(1, LocalDate.of(2026, 1, 5));

        servico.emprestarLivro(10, 2, LocalDate.of(2026, 2, 1));
        servico.devolverLivro(2, LocalDate.of(2026, 2, 5));

        servico.emprestarLivro(11, 1, LocalDate.of(2026, 3, 1));
        servico.devolverLivro(3, LocalDate.of(2026, 3, 5));

        servico.emprestarLivro(12, 2, LocalDate.of(2026, 4, 1));
        servico.devolverLivro(4, LocalDate.of(2026, 4, 5));

        var top3 = servico.topTresLivrosMaisEmprestados();

        assertEquals(3, top3.size());
        assertEquals(livro1, top3.get(0).getKey());
        assertEquals(2L, top3.get(0).getValue());
        assertEquals(livro3, top3.get(1).getKey());
        assertEquals(1L, top3.get(1).getValue());
        assertEquals(livro2, top3.get(2).getKey());
        assertEquals(1L, top3.get(2).getValue());
    }

    @Test
    void deveAgruparEmprestimosPorMesEmOrdemCronologica() throws Exception {
        LocalDate nascimento = LocalDate.of(2000, 1, 1);
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", nascimento));
        usuarios.salvar(new Usuario(2, "Bruno", "bruno@mail.com", nascimento));
        usuarios.salvar(new Usuario(3, "Carla", "carla@mail.com", nascimento));

        livros.salvar(new Livro(10, "Livro A", "Autor A", 2000));
        livros.salvar(new Livro(11, "Livro B", "Autor B", 2001));
        livros.salvar(new Livro(12, "Livro C", "Autor C", 2002));

        servico.emprestarLivro(10, 1, LocalDate.of(2026, 3, 10));
        servico.emprestarLivro(11, 2, LocalDate.of(2026, 1, 5));
        servico.emprestarLivro(12, 3, LocalDate.of(2026, 3, 22));

        var porMes = servico.emprestimosPorMes();

        assertEquals(2, porMes.size());
        assertEquals(java.time.Month.JANUARY, porMes.get(0).getKey());
        assertEquals(1L, porMes.get(0).getValue());
        assertEquals(java.time.Month.MARCH, porMes.get(1).getKey());
        assertEquals(2L, porMes.get(1).getValue());
    }

    @Test
    void deveRetornarTotalDeMultaApenasParaUsuariosComMultaPendenteMaiorQueZero() throws Exception {
        LocalDate nascimento = LocalDate.of(2000, 1, 1);
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", nascimento));
        usuarios.salvar(new Usuario(2, "Bruno", "bruno@mail.com", nascimento));
        usuarios.salvar(new Usuario(3, "Carla", "carla@mail.com", nascimento));

        livros.salvar(new Livro(10, "Livro A", "Autor A", 2000));
        livros.salvar(new Livro(11, "Livro B", "Autor B", 2001));
        livros.salvar(new Livro(12, "Livro C", "Autor C", 2002));

        servico.emprestarLivro(10, 1, LocalDate.of(2026, 2, 1));
        servico.devolverLivro(1, LocalDate.of(2026, 2, 18));

        servico.emprestarLivro(11, 2, LocalDate.of(2026, 2, 1));
        servico.devolverLivro(2, LocalDate.of(2026, 2, 10));

        servico.emprestarLivro(12, 3, LocalDate.of(2026, 2, 1));
        servico.devolverLivro(3, LocalDate.of(2026, 2, 17));
        servico.pagarMulta(3);

        var multas = servico.totalMultarUsuario();

        assertEquals(1, multas.size());
        assertEquals(6.0, multas.get("Ana"));
        assertFalse(multas.containsKey("Bruno"));
        assertFalse(multas.containsKey("Carla"));
    }

    @Test
    void deveRetornarUsuarioComMaisEmprestimos() throws Exception {
        assertTrue(servico.usuarioMaisEmprestimos().isEmpty());

        LocalDate nascimento = LocalDate.of(2000, 1, 1);
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", nascimento));
        usuarios.salvar(new Usuario(2, "Bruno", "bruno@mail.com", nascimento));

        livros.salvar(new Livro(10, "Livro A", "Autor A", 2000));
        livros.salvar(new Livro(11, "Livro B", "Autor B", 2001));
        livros.salvar(new Livro(12, "Livro C", "Autor C", 2002));

        servico.emprestarLivro(10, 1, LocalDate.of(2026, 6, 1));
        servico.devolverLivro(1, LocalDate.of(2026, 6, 5));

        servico.emprestarLivro(11, 1, LocalDate.of(2026, 6, 6));
        servico.devolverLivro(2, LocalDate.of(2026, 6, 10));

        servico.emprestarLivro(12, 2, LocalDate.of(2026, 6, 1));

        var campeao = servico.usuarioMaisEmprestimos();

        assertTrue(campeao.isPresent());
        assertEquals("Ana", campeao.get().getKey());
        assertEquals(2L, campeao.get().getValue());
    }

    @Test
    void deveRetornarAutoresDistintosEmOrdemAlfabeticaIgnorandoCase() {
        livros.salvar(new Livro(10, "Livro 1", "zeca", 2001));
        livros.salvar(new Livro(11, "Livro 2", "Ana", 2002));
        livros.salvar(new Livro(12, "Livro 3", "Bruno", 2003));

        List<String> autores = servico.autoresDistintosEmOrdemAlfabetica();

        assertEquals(List.of("Ana", "Bruno", "zeca"), autores);
    }

    @Test
    void deveRetornarApenasLivrosQueNuncaForamEmprestados() throws Exception {
        usuarios.salvar(new Usuario(1, "Ana", "ana@mail.com", LocalDate.of(2000, 1, 1)));

        Livro emprestado = new Livro(10, "Livro Emprestado", "Autor A", 2000);
        Livro nuncaEmprestado = new Livro(11, "Livro Livre", "Autor B", 2005);

        livros.salvar(emprestado);
        livros.salvar(nuncaEmprestado);

        servico.emprestarLivro(10, 1, HOJE);

        List<Livro> resultado = servico.livrosNuncaEmprestados();

        assertEquals(1, resultado.size());
        assertEquals(nuncaEmprestado, resultado.getFirst());
    }
    }





