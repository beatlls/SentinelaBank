package com.sentinelabank.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conta")
public class Conta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //RN02 : não podem existir duas contas com o mesmo número
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @Column(name = "nome_estabelecimento", nullable = false, length = 150)
    private String nomeEstabelecimento;

    //CPF (11 dígitos) ou CNPJ (14 dígitos), guardado só com números
    @Column(nullable = false, length = 14)
    private String documento;

    @Column(nullable = false)
    private Boolean ativo = true;

    //uptable = false, deppois de criada, a dara nunca muda
    @Column(name = "data_criação", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    //um usuário é títular de no máximo uma conta.
    //LAZY: só busca o usuário no banco quando alguém solicitar
    //unique = true no JoinColumn impede duas contas para  o mesmo usuário.

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titular_id", nullable = false, unique = true)
    private Usuario titular;

    public Conta(String numero, String nomeEstabelecimento, String documento, Usuario titular) {
        this.numero = numero;
        this.nomeEstabelecimento = nomeEstabelecimento;
        this.documento = documento;
        this.titular = titular;
        this.ativo = true;
    }

    public Conta(){

    }

    //@PrePersist roda sozinho logo antes do INSERT no banco

    @PrePersist
    void prePersist(){
        if (dataCriacao == null){
            dataCriacao = LocalDateTime.now();
        }
    }

    //Métods solicitados no diagrama

    public  void ativar(){
        this.ativo = true;
    }

    public void desativar(){
        this.ativo = false;
    }

    //métodos de ajuda que vamos usar nas regras

    public boolean isAtiva(){
        return Boolean.TRUE.equals(ativo);
    }

    // responde se esta conta é do usuário informado (RN05)
    public boolean pertenceA(Usuario usuario){
        return titular != null && usuario != null && titular.getId() != null && titular.getId().equals((usuario.getId()));
    }

    public Long getId(){
        return id;
    }
    public void setId(Long id){
        this.id = id;
    }

    public String getNumero(){
        return numero;
    }
    public void setNumero(String numero){
        this.numero = numero;
    }

    public String getNomeEstabelecimento() {
        return nomeEstabelecimento;
    }
    public void setNomeEstabelecimento(String nomeEstabelecimento) {
        this.nomeEstabelecimento = nomeEstabelecimento;
    }

    public String getDocumento() {
        return documento;
    }
    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public Boolean getAtivo() {
        return ativo;
    }
    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }
    public void setDataCriacao(LocalDateTime dataCriacao) {
        this.dataCriacao = dataCriacao;
    }

    public Usuario getTitular() {
        return titular;
    }
    public void setTitular(Usuario titular) {
        this.titular = titular;
    }
}







}
