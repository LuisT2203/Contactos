package com.terandigital.contactos.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.terandigital.contactos.dto.ContactoForm;
import com.terandigital.contactos.exception.ReglaNegocioException;
import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.TipoContacto;
import com.terandigital.contactos.model.TipoDocumento;
import com.terandigital.contactos.model.TipoTelefono;
import com.terandigital.contactos.service.ContactoService;

import jakarta.validation.Valid;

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

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        return formulario(new ContactoForm(), false, null, model);
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("form") ContactoForm form, BindingResult result,
            Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formulario(form, false, null, model);
        }
        try {
            Persona creada = contactoService.crear(form);
            redirect.addFlashAttribute("mensaje", "Contacto creado.");
            return "redirect:/contactos/" + creada.getId();
        } catch (ReglaNegocioException e) {
            result.reject("regla", e.getMessage());
            return formulario(form, false, null, model);
        }
    }

    @GetMapping("/{id}/editar")
    public String editarFormulario(@PathVariable Long id, Model model,
            RedirectAttributes redirect) {
        Persona persona = contactoService.obtener(id);
        if (persona.isArchivado()) {
            redirect.addFlashAttribute("error",
                    "El contacto está archivado. Restauralo para editarlo.");
            return "redirect:/contactos/" + id;
        }
        return formulario(contactoService.formularioEdicion(persona), true, id, model);
    }

    @PostMapping("/{id}")
    public String editar(@PathVariable Long id, @Valid @ModelAttribute("form") ContactoForm form,
            BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            form.setFotoActual(contactoService.obtener(id).getFotoPath());
            return formulario(form, true, id, model);
        }
        try {
            contactoService.editar(id, form);
            redirect.addFlashAttribute("mensaje", "Contacto actualizado.");
            return "redirect:/contactos/" + id;
        } catch (ReglaNegocioException e) {
            result.reject("regla", e.getMessage());
            form.setFotoActual(contactoService.obtener(id).getFotoPath());
            return formulario(form, true, id, model);
        }
    }

    @PostMapping("/{id}/archivar")
    public String archivar(@PathVariable Long id, RedirectAttributes redirect) {
        contactoService.archivar(id);
        redirect.addFlashAttribute("mensaje", "Contacto archivado.");
        return "redirect:/contactos";
    }

    @PostMapping("/{id}/restaurar")
    public String restaurar(@PathVariable Long id, RedirectAttributes redirect) {
        contactoService.restaurar(id);
        redirect.addFlashAttribute("mensaje", "Contacto restaurado.");
        return "redirect:/contactos/" + id;
    }

    private String formulario(ContactoForm form, boolean edicion, Long id, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("edicion", edicion);
        model.addAttribute("contactoId", id);
        model.addAttribute("tiposContacto", TipoContacto.values());
        model.addAttribute("tiposDocumento", TipoDocumento.values());
        model.addAttribute("tiposTelefono", TipoTelefono.values());
        model.addAttribute("accion", edicion ? "/contactos/" + id : "/contactos");
        model.addAttribute("titulo", edicion ? "Editar contacto" : "Nuevo contacto");
        return "contactos/formulario";
    }
}
