package com.terandigital.contactos.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.TipoContacto;
import com.terandigital.contactos.service.ContactoService;

@Controller
@RequestMapping("/contactos")
public class ContactoController {

    private final ContactoService contactoService;

    public ContactoController(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) TipoContacto tipo,
            @RequestParam(defaultValue = "false") boolean archivados,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<Persona> contactos = contactoService.buscar(q, tipo, archivados, page);

        model.addAttribute("contactos", contactos);
        model.addAttribute("q", q);
        model.addAttribute("tipo", tipo);
        model.addAttribute("archivados", archivados);
        model.addAttribute("tipos", TipoContacto.values());
        model.addAttribute("titulo", archivados ? "Contactos archivados" : "Contactos");
        return "contactos/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Persona contacto = contactoService.obtener(id);
        model.addAttribute("contacto", contacto);
        model.addAttribute("titulo", contacto.getNombreCompleto());
        return "contactos/detalle";
    }
}
