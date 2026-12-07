// Punto de venta. Los importes de la pantalla son solo informativos: el total que
// se guarda lo calcula el servidor a partir del producto y la cantidad.
(() => {
    const formulario = document.getElementById('formulario-venta');
    if (!formulario) return;

    const buscador = document.getElementById('buscador');
    const resultados = document.getElementById('resultados');
    const sinResultados = document.getElementById('sin-resultados');
    const productos = [...resultados.querySelectorAll('[data-id]')];
    const partidas = document.getElementById('partidas');
    const aviso = document.getElementById('aviso');
    const registrar = document.getElementById('registrar');
    let enviando = false;

    // Para buscar sin distinguir mayúsculas ni acentos
    const normalizar = texto => texto.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase().trim();

    // Se opera en centavos enteros para no arrastrar errores de redondeo
    const centavos = precio => Math.round(Number(precio) * 100);
    const dinero = valor => '$' + (valor / 100).toLocaleString('es-MX',
        {minimumFractionDigits: 2, maximumFractionDigits: 2});

    function crear(etiqueta, clase, texto) {
        const elemento = document.createElement(etiqueta);
        if (clase) elemento.className = clase;
        if (texto !== undefined) elemento.textContent = texto;
        return elemento;
    }

    function coincidencias() {
        const texto = normalizar(buscador.value);
        return productos.filter(p => texto !== '' && normalizar(p.dataset.nombre).includes(texto));
    }

    function filtrar() {
        const visibles = coincidencias();
        productos.forEach(p => p.hidden = !visibles.includes(p));
        resultados.hidden = visibles.length === 0;
        sinResultados.hidden = visibles.length > 0 || buscador.value.trim() === '';
    }

    function calcular() {
        let total = 0;
        [...partidas.rows].forEach((fila, i) => {
            const id = fila.querySelector('input[type=hidden]');
            const cantidad = fila.querySelector('input[type=number]');
            // Spring necesita índices consecutivos: partidas[0], partidas[1], ...
            id.name = `partidas[${i}].idProducto`;
            cantidad.name = `partidas[${i}].cantidad`;
            const subtotal = centavos(fila.dataset.precio) * Math.max(0, Math.trunc(Number(cantidad.value)));
            fila.querySelector('.importe').textContent = dinero(subtotal);
            total += subtotal;
        });
        document.getElementById('subtotal').textContent = dinero(total);
        document.getElementById('total').textContent = dinero(total);
        document.getElementById('venta-vacia').hidden = partidas.rows.length > 0;
    }

    // Agrega el producto a la venta; si ya estaba, suma a su cantidad
    function agregar(producto, unidades = 1) {
        const {id, nombre, precio, existencia} = producto.dataset;
        aviso.hidden = true;

        const anterior = [...partidas.rows].find(f => f.dataset.id === id);
        if (anterior) {
            const cantidad = anterior.querySelector('input[type=number]');
            cantidad.value = Number(cantidad.value) + unidades;
            calcular();
            return;
        }

        const fila = partidas.insertRow();
        fila.dataset.id = id;
        fila.dataset.precio = precio;

        const celdaNombre = fila.insertCell();
        celdaNombre.append(crear('strong', '', nombre), crear('div', 'small text-secondary', `Hay ${existencia}`));

        const oculto = crear('input');
        oculto.type = 'hidden';
        oculto.value = id;
        const cantidad = crear('input', 'form-control campo-cantidad');
        cantidad.type = 'number';
        cantidad.min = '1';
        cantidad.step = '1';
        cantidad.required = true;
        cantidad.value = unidades;
        cantidad.setAttribute('aria-label', `Cantidad de ${nombre}`);
        cantidad.addEventListener('input', calcular);
        fila.insertCell().append(oculto, cantidad);

        fila.insertCell().append(dinero(centavos(precio)));
        fila.cells[2].className = 'text-end';
        const importe = fila.insertCell();
        importe.className = 'text-end importe';

        const quitar = crear('button', 'btn btn-peligro');
        quitar.type = 'button';
        quitar.setAttribute('aria-label', `Quitar ${nombre}`);
        quitar.append(crear('i', 'bi bi-trash'));
        quitar.addEventListener('click', () => {
            fila.remove();
            calcular();
            buscador.focus();
        });
        const celdaQuitar = fila.insertCell();
        celdaQuitar.className = 'text-end';
        celdaQuitar.append(quitar);

        calcular();
    }

    function elegir(producto) {
        agregar(producto);
        buscador.value = '';
        filtrar();
        buscador.focus();
    }

    buscador.addEventListener('input', filtrar);
    productos.forEach(p => p.addEventListener('click', () => elegir(p)));

    // Enter no registra la venta: en el buscador agrega y en una cantidad regresa al buscador
    formulario.addEventListener('keydown', evento => {
        if (evento.key !== 'Enter' || evento.target.tagName !== 'INPUT') return;
        evento.preventDefault();
        if (evento.target === buscador) {
            const primero = coincidencias()[0];
            if (primero) elegir(primero);
        } else {
            buscador.focus();
        }
    });

    formulario.addEventListener('submit', evento => {
        if (partidas.rows.length === 0) {
            evento.preventDefault();
            aviso.textContent = 'La venta debe incluir al menos un producto';
            aviso.hidden = false;
            buscador.focus();
            return;
        }
        // Un doble clic no debe registrar la venta dos veces
        if (enviando) {
            evento.preventDefault();
            return;
        }
        enviando = true;
        registrar.disabled = true;
        registrar.textContent = 'Registrando…';
    });

    // Al volver con el botón "atrás" se carga la pantalla limpia, no la venta ya enviada
    window.addEventListener('pageshow', evento => {
        if (evento.persisted) window.location.reload();
    });

    // Si la venta anterior se rechazó, se recupera lo capturado para corregirlo
    let faltantes = false;
    formulario.querySelectorAll('.partida-previa').forEach(({dataset}) => {
        const producto = productos.find(p => p.dataset.id === dataset.id);
        if (producto) agregar(producto, Number(dataset.cantidad));
        else faltantes = true;
    });
    if (faltantes) {
        aviso.textContent = 'Se quitó de la venta un producto que ya no tiene existencia. Revísala antes de registrar.';
        aviso.hidden = false;
    }

    calcular();
})();
