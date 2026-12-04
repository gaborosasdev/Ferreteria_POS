
package com.ferreteria.chat.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ferreteria.chat.model.Conversacion;

public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {

    List<Conversacion> findByClienteId(Long clienteId);

    List<Conversacion> findByUsuarioAsignadoId(Long usuarioAsignadoId);

}
