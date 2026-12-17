package biblioteca.servico;


import biblioteca.excecao.DevolucaoRepetidaException;
import biblioteca.excecao.EntidadeNaoEncontradaException;
import biblioteca.excecao.LivroIndisponivelException;
import biblioteca.excecao.UsuarioBloqueadoException;
import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Livro;
import biblioteca.modelo.Usuario;
import biblioteca.repositorio.Repositorio;

import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


public class BibliotecaService {
    private static final int LIMITE_EMPRESTIMOS = 3;
    private static final int IDADE_MINIMA = 12;
    private static final int PRAZO_DIAS = 14;
    private int proximoIdEmprestimo = 1;

    private final Repositorio<Emprestimo, Integer> emprestimos;
    private final Repositorio<Livro, Integer> livros;
    private final Repositorio<Usuario, Integer> usuarios;

    public BibliotecaService(Repositorio<Emprestimo, Integer> emprestimo, Repositorio<Livro, Integer> livro, Repositorio<Usuario, Integer> usuario) {
        this.emprestimos = emprestimo;
        this.livros = livro;
        this.usuarios = usuario;

    }



    public void cadastrarLivro(Livro livro){
        if(livro == null) throw new IllegalArgumentException("Livro não pode ser nulo");
        if (livros.buscarPorId(livro.id()).isPresent()) throw new IllegalArgumentException("Já existe um livro com o id: " + livro.id());

        livros.salvar(livro);

    }

    public void cadastrarUsuario(Usuario usuario){
        if(usuario == null) throw new IllegalArgumentException("Usuario não pode ser nulo");
        if (usuarios.buscarPorId(usuario.getId()).isPresent()) throw new IllegalArgumentException("Já existe um usuario com o id: " + usuario.getId());

        usuarios.salvar(usuario);

    }


    public void emprestarLivro(int idLivro, int idUsuario, LocalDate hoje) throws EntidadeNaoEncontradaException, UsuarioBloqueadoException, LivroIndisponivelException {
        Livro livro = livros.buscarPorId(idLivro)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Livro não encontrado: " + idLivro));
        Usuario usuario = usuarios.buscarPorId(idUsuario)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Usuário não encontrado: " + idUsuario));
        validarMultaPendente(usuario);
        validarLimite(usuario);
        validarIdade(usuario, hoje);
        validarLivroDisponivel(livro);

        Emprestimo emprestimo = new Emprestimo(proximoIdEmprestimo++,livro,usuario,hoje,hoje.plusDays(PRAZO_DIAS));
        emprestimos.salvar(emprestimo);





    }



    public void devolverLivro(int idEmprestimo ,LocalDate hoje) throws EntidadeNaoEncontradaException {
        Emprestimo emprestimo = emprestimos.buscarPorId(idEmprestimo)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Emprestimo não encontrado: " + idEmprestimo));

        if (emprestimo.getDataDevolucao().isPresent()) {
            String dataFormatada = emprestimo.getDataDevolucao()
                    .map(LocalDate::toString)
                    .orElse("data desconhecida");
            throw new DevolucaoRepetidaException("O livro já foi devolvido na data: " + dataFormatada);
        }
        emprestimo.registrarDevolucao(hoje);

        double multa = valorMulta(emprestimo,hoje);
        if(multa > 0){
            emprestimo.getUsuario().registarMulta(multa);
        }
    }

    public void pagarMulta(int idUsuario) throws EntidadeNaoEncontradaException {
        Usuario usuario = usuarios.buscarPorId(idUsuario)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Usuário não encontrado: " + idUsuario));
        usuario.removerMulta();

    }

    //  ----- Relatorios ----

    public List<Emprestimo> emprestimosAtrasados(LocalDate hoje){
        return emprestimos.listarTodos().stream()
                .filter(s-> s.getDataDevolucao().isEmpty())
                .filter(s-> s.getDataPrevistaDevolucao().isBefore(hoje))
                .toList();
    }

    public List<Map.Entry<Livro, Long>> topTresLivrosMaisEmprestados() {
        return emprestimos.listarTodos().stream()
                .collect(Collectors.groupingBy(Emprestimo::getLivro, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<Livro, Long>comparingByValue().reversed()
                        .thenComparing(e -> e.getKey().titulo()))
                .limit(3)
                .toList();
    }


    public List<Map.Entry<Month,Long>> emprestimosPorMes(){
        return emprestimos.listarTodos().stream()
                .collect(Collectors.groupingBy(e-> e.getDataEmprestimo().getMonth(),Collectors.counting()))
                .entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
    }

    public Map<String,Double> totalMultarUsuario(){

        return usuarios.listarTodos().stream()
                .filter(u -> u.isMultaPendente() && u.getMultaDevida() > 0)
                .collect(Collectors.toMap(Usuario::getNome, Usuario::getMultaDevida,Double::sum));

    }

    public Optional<Map.Entry<String, Long>> usuarioMaisEmprestimos(){
        return emprestimos.listarTodos().stream()
                .collect(Collectors.groupingBy(e-> e.getUsuario().getNome(),Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue());
    }

    public List<String> autoresDistintosEmOrdemAlfabetica(){
       return livros.listarTodos().stream()
               .map(Livro::autor)
               .distinct()
               .sorted(String.CASE_INSENSITIVE_ORDER)
               .toList();
    }

    public List<Livro> livrosNuncaEmprestados(){
         Set<Integer> idsEmprestados =  emprestimos.listarTodos().stream()
                 .map(e->e.getLivro().id()).collect(Collectors.toSet());
         return livros.listarTodos().stream()
                 .filter(l->!idsEmprestados.contains(l.id()))
                 .toList();
    }











     // ------ Validações ------

    private void validarLivroDisponivel(Livro livro) throws LivroIndisponivelException {
        boolean livroEmprestado = emprestimos.listarTodos().stream().filter(e -> e.getLivro().id() == livro.id()).anyMatch(Emprestimo::estaAtivo);
        if(livroEmprestado){
            throw new LivroIndisponivelException("O livro ja foi emprestado ! ");
        }


    }
    private double valorMulta(Emprestimo emprestimo,LocalDate hoje){
        long diferencaDias = ChronoUnit.DAYS.between(emprestimo.getDataPrevistaDevolucao(),hoje);
        double valorMulta = 0;
        if(diferencaDias > 0){
            valorMulta = diferencaDias * 2;
        }
        return valorMulta;
    }



    private void validarLimite(Usuario usuario) throws UsuarioBloqueadoException {
        long count = emprestimos.listarTodos().stream().filter(Emprestimo::estaAtivo).filter(e -> e.getUsuario().equals(usuario)).count();

        if (count >= LIMITE_EMPRESTIMOS) {
            throw new UsuarioBloqueadoException("limite de " + LIMITE_EMPRESTIMOS + " empréstimos ativos atingido");
        }
    }


    private void validarMultaPendente(Usuario usuario) throws UsuarioBloqueadoException {
        if (usuario.isMultaPendente()) {
            throw new UsuarioBloqueadoException("O usuario tem multas pendentes");
        }
    }

    private void validarIdade(Usuario usuario, LocalDate hoje) throws UsuarioBloqueadoException {
        if (usuario.idadeEm(hoje) < IDADE_MINIMA) {
            throw new UsuarioBloqueadoException("Idade mínima: " + IDADE_MINIMA + " anos");
        }
    }





}
