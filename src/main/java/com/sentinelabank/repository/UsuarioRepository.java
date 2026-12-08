package com.sentinelabank.repository;

//Jpa Repository <Usuario, long> : repositório de Usuario, cujo id é Long.
//só de estender, já ganhamos save, findByid, FindAll, delete

import com.sentinelabank.entity.Usuario;
import com.sentinelabank.enums.PerfilUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    boolean existsByEmail(String email);

    boolean existsByPerfil(PerfilUsuario perfil);

    // o "Optional = "pode ter ou não ter". Evita receber null.
    Optional<Usuario> findByEmail(String email);
}
