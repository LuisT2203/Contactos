(() => {
    const tipo = document.querySelector('[name="tipoContacto"]');
    const perfilCliente = document.getElementById('perfil-cliente');
    const perfilProveedor = document.getElementById('perfil-proveedor');

    const actualizarPerfil = () => {
        const valor = tipo ? tipo.value : 'CLIENTE';
        if (perfilCliente) {
            perfilCliente.hidden = valor !== 'CLIENTE';
        }
        if (perfilProveedor) {
            perfilProveedor.hidden = valor !== 'PROVEEDOR';
        }
    };

    if (tipo) {
        tipo.addEventListener('change', actualizarPerfil);
        actualizarPerfil();
    }

    const agregarFila = (contenedorSelector, boton, selectorFoco) => {
        if (!boton) {
            return;
        }
        boton.addEventListener('click', () => {
            const contenedor = document.querySelector(contenedorSelector);
            const fila = contenedor ? contenedor.querySelector('.extra-row') : null;
            if (!fila) {
                boton.disabled = true;
                return;
            }
            fila.classList.remove('extra-row');
            const foco = fila.querySelector(selectorFoco);
            if (foco) {
                foco.focus();
            }
            const siguiente = contenedor.querySelector('.extra-row');
            if (!siguiente) {
                boton.disabled = true;
            }
        });
    };

    agregarFila('#telefonos', document.querySelector('[data-add-phone]'), 'input[type="tel"]');
    agregarFila('#correos', document.querySelector('[data-add-email]'), 'input[type="email"]');

    document.querySelectorAll('[data-remove-row]').forEach((boton) => {
        boton.addEventListener('click', () => {
            const fila = boton.closest('.contact-row');
            if (!fila) {
                return;
            }
            fila.querySelectorAll('input').forEach((input) => {
                input.value = '';
            });
            if (fila.dataset.index !== '0') {
                fila.classList.add('extra-row');
            }
        });
    });
})();
