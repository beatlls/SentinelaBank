package com.sentinelabank.entity;

import com.sentinelabank.enums.PerfilUsuario;
import jakarta.persistence.*;

@Entity
@Table(name = "usuario") //nome da tabela ("user" é palavra reservada em algum bancos)
public class Usuario {

    //chave primária
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false, length = 120) //Not null no banco
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    //nunca guardamos a senha pura, só o "hash" (a senha embaralhada).
    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    //EnumType.String grava "Lojista" no banco, e não o 0 ou 1.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PerfilUsuario perfil;

    @Column(nullable = false)
    private Boolean ativo = true;

    //construtor JPA
    public Usuario() {

    }


    //Construtor para a gente criar usuários no código
    public Usuario(String nome, String email, String senhaHash, PerfilUsuario perfil) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.ativo = true;
    }

    //Verificando se o usúario tem aquele perfil
    public boolean possuiPerfil(PerfilUsuario perfil) {
        return this.perfil == perfil;
    }

    //Aqui os Getters e Setters
    public Long getId(){
        return id;
    }
    public void setId(long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public void setPerfil(PerfilUsuario perfil) {
        this.perfil = perfil;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }
}
