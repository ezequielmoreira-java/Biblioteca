package biblioteca.modelo;

import java.time.LocalDate;
import java.util.Optional;

public class Emprestimo {
    private final int id;
    private final Livro livro;
    private final Usuario usuario;
    private final LocalDate dataEmprestimo;
    private final LocalDate dataPrevistaDevolucao;
    private LocalDate dataDevolucao;


    public Emprestimo( int id,Livro livro, Usuario usuario, LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        if(usuario == null|| livro == null) {
            throw new IllegalArgumentException("Usuario ou Livro invalidos");
        }
        if(dataEmprestimo==null || dataPrevistaDevolucao==null) {
            throw new IllegalArgumentException("Data de Emprestimo ou data Prevista de Devolução invalidas");
        }
        if(dataPrevistaDevolucao.isBefore(dataEmprestimo)) {
            throw new IllegalArgumentException("A data de devolução não pode ser antes da data de emprestimo");
        }
        this.id = id;
        this.livro = livro;
        this.usuario = usuario;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
    }

    public Optional<LocalDate> getDataDevolucao() {
        return Optional.ofNullable(this.dataDevolucao);
    }
    public boolean estaAtivo(){
        return getDataDevolucao().isEmpty();
    }

    public Livro getLivro() {
        return livro;
    }

    public Usuario getUsuario() {
        return usuario;
    }
    public void registrarDevolucao(LocalDate data){
        if(dataDevolucao != null) throw new IllegalStateException("A data de devolução já existe !");

        if(data.isBefore(dataEmprestimo)) throw new IllegalArgumentException("A data de devolução não pode ser antes da data do emprestimo!");

        if(data == null) throw new IllegalArgumentException("Data de devolução invalida !");
        dataDevolucao = data;


    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public int getId() {
        return id;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Emprestimo that = (Emprestimo) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }


}
