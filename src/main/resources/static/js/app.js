const IMG_PADRAO = '/img/produtos/hardware.svg';

const WHITELABEL_PADRAO = {
    nome: 'TechStore',
    logo: 'TS',
    slogan: 'Loja Virtual de Informática',
    bannerTitulo: 'Hardware e Tecnologia de Alta Performance',
    bannerSubtitulo: 'Notebooks, periféricos gamers, monitores e upgrades com garantia e estoque em tempo real.',
    cor: '#2563eb',
    whatsapp: '5561999999999'
};

const estado = {
    token: localStorage.getItem('ts_token') || null,
    usuario: JSON.parse(localStorage.getItem('ts_usuario') || 'null'),
    whitelabel: { ...WHITELABEL_PADRAO, ...JSON.parse(localStorage.getItem('ts_whitelabel') || '{}') },
    catalogoCache: [],
    produtosAdminCache: [],
    produtoSelecionadoId: null,
    pedidoParaCancelarId: null,
    carrinhoAtual: null,
    chartCategorias: null,
    chartStatus: null
};

function formatarMoeda(valor) {
    return Number(valor || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function formatarData(iso) {
    if (!iso) return '-';
    return new Date(iso).toLocaleString('pt-BR');
}

function resolverImagem(url) {
    return (url && url.trim()) ? url.trim() : IMG_PADRAO;
}

function mostrarAlerta(mensagem, tipo = 'success') {
    const el = document.getElementById('alerta-global');
    el.textContent = mensagem;
    el.className = `alert alert-${tipo} no-print`;
    el.classList.remove('hidden');
    window.scrollTo({ top: 0, behavior: 'smooth' });
    clearTimeout(window._alertaTimer);
    window._alertaTimer = setTimeout(() => el.classList.add('hidden'), 6000);
}

function limparAlerta() {
    document.getElementById('alerta-global').classList.add('hidden');
}

async function apiFetch(url, options = {}) {
    const isFormData = options.body instanceof FormData;
    const headers = { ...(options.headers || {}) };
    if (!isFormData && !headers['Content-Type']) {
        headers['Content-Type'] = 'application/json';
    }
    if (estado.token) {
        headers['Authorization'] = `Bearer ${estado.token}`;
    }

    const resp = await fetch(url, { ...options, headers });
    const texto = await resp.text();
    let dados = null;
    try { dados = texto ? JSON.parse(texto) : null; } catch { dados = { mensagem: texto }; }

    if (!resp.ok) {
        let msg = dados?.mensagem || `Erro HTTP ${resp.status}`;
        if (dados?.detalhes) {
            const lista = Object.values(dados.detalhes).join(' | ');
            if (lista) msg = lista;
        }
        const err = new Error(msg);
        err.status = resp.status;
        throw err;
    }
    return dados;
}

// ================= WHITE-LABEL =================

function aplicarWhiteLabel() {
    const wl = estado.whitelabel;
    document.documentElement.style.setProperty('--primary', wl.cor || '#2563eb');
    document.title = `${wl.nome} — ${wl.slogan}`;
    document.getElementById('wl-logo').textContent = wl.logo || 'TS';
    document.getElementById('wl-nome').textContent = wl.nome || 'TechStore';
    document.getElementById('wl-slogan').textContent = wl.slogan || '';
    document.getElementById('wl-banner-titulo').textContent = wl.bannerTitulo || '';
    document.getElementById('wl-banner-subtitulo').textContent = wl.bannerSubtitulo || '';

    const numeroLimpo = (wl.whatsapp || '').replace(/\D/g, '') || '5561999999999';
    const msgPadrao = encodeURIComponent(`Olá! Vim pela loja ${wl.nome} e gostaria de atendimento.`);
    document.getElementById('btn-whatsapp-float').href = `https://wa.me/${numeroLimpo}?text=${msgPadrao}`;

    // Preenche formulário na aba Personalizar
    document.getElementById('cfg-nome').value = wl.nome;
    document.getElementById('cfg-logo').value = wl.logo;
    document.getElementById('cfg-slogan').value = wl.slogan;
    document.getElementById('cfg-whatsapp').value = wl.whatsapp;
    document.getElementById('cfg-banner-titulo').value = wl.bannerTitulo;
    document.getElementById('cfg-banner-subtitulo').value = wl.bannerSubtitulo;
    document.getElementById('cfg-cor').value = wl.cor;
}

function definirCorPreset(cor) {
    document.getElementById('cfg-cor').value = cor;
}

function salvarWhiteLabel(event) {
    event.preventDefault();
    estado.whitelabel = {
        nome: document.getElementById('cfg-nome').value.trim() || WHITELABEL_PADRAO.nome,
        logo: (document.getElementById('cfg-logo').value.trim() || WHITELABEL_PADRAO.logo).toUpperCase(),
        slogan: document.getElementById('cfg-slogan').value.trim() || WHITELABEL_PADRAO.slogan,
        whatsapp: document.getElementById('cfg-whatsapp').value.trim() || WHITELABEL_PADRAO.whatsapp,
        bannerTitulo: document.getElementById('cfg-banner-titulo').value.trim() || WHITELABEL_PADRAO.bannerTitulo,
        bannerSubtitulo: document.getElementById('cfg-banner-subtitulo').value.trim() || WHITELABEL_PADRAO.bannerSubtitulo,
        cor: document.getElementById('cfg-cor').value || WHITELABEL_PADRAO.cor
    };
    localStorage.setItem('ts_whitelabel', JSON.stringify(estado.whitelabel));
    aplicarWhiteLabel();
    mostrarAlerta('Identidade visual da loja atualizada com sucesso!');
}

function resetarWhiteLabel() {
    estado.whitelabel = { ...WHITELABEL_PADRAO };
    localStorage.removeItem('ts_whitelabel');
    aplicarWhiteLabel();
    mostrarAlerta('Identidade visual restaurada para o padrão TechStore.');
}

// ================= MENU & NAVEGAÇÃO =================

function atualizarMenu() {
    const logado = Boolean(estado.token && estado.usuario);
    const isAdmin = logado && estado.usuario.perfil === 'ADMIN';
    const isCliente = logado && estado.usuario.perfil === 'CLIENTE';

    document.getElementById('btn-nav-auth').classList.toggle('hidden', logado);
    document.getElementById('btn-nav-sair').classList.toggle('hidden', !logado);
    document.getElementById('btn-nav-carrinho').classList.toggle('hidden', !isCliente);
    document.getElementById('btn-nav-pedidos').classList.toggle('hidden', !isCliente);
    document.getElementById('btn-nav-admin').classList.toggle('hidden', !isAdmin);

    const badge = document.getElementById('user-badge');
    if (logado) {
        badge.textContent = `${estado.usuario.nome} (${estado.usuario.perfil})`;
        badge.classList.remove('hidden');
    } else {
        badge.classList.add('hidden');
    }

    if (isCliente) {
        atualizarBadgeCarrinho();
    } else {
        document.getElementById('badge-carrinho').classList.add('hidden');
    }
}

async function atualizarBadgeCarrinho() {
    const badgeEl = document.getElementById('badge-carrinho');
    if (!estado.token || estado.usuario?.perfil !== 'CLIENTE') {
        badgeEl.classList.add('hidden');
        return;
    }
    try {
        const carrinho = await apiFetch('/api/carrinho');
        const totalItens = (carrinho.itens || []).reduce((acc, i) => acc + i.quantidade, 0);
        badgeEl.textContent = totalItens;
        badgeEl.classList.toggle('hidden', totalItens === 0);
    } catch {
        badgeEl.classList.add('hidden');
    }
}

function navegar(view) {
    limparAlerta();
    document.querySelectorAll('.view').forEach(v => v.classList.add('hidden'));
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));

    const sec = document.getElementById(`view-${view}`);
    if (sec) sec.classList.remove('hidden');

    const btn = document.querySelector(`.nav-btn[data-view="${view}"]`);
    if (btn) btn.classList.add('active');

    if (view === 'catalogo') carregarCatalogo();
    if (view === 'carrinho') carregarCarrinho();
    if (view === 'pedidos') carregarMeusPedidos();
    if (view === 'admin') alternarAbaAdmin('dashboard');
}

function fecharModal(id) {
    document.getElementById(id).classList.add('hidden');
}

function sair() {
    estado.token = null;
    estado.usuario = null;
    localStorage.removeItem('ts_token');
    localStorage.removeItem('ts_usuario');
    atualizarMenu();
    navegar('catalogo');
    mostrarAlerta('Sessão encerrada com sucesso.');
}

// ================= AUTENTICAÇÃO (UC001 / UC002) =================

function preencherDemo(email, senha) {
    document.getElementById('login-email').value = email;
    document.getElementById('login-senha').value = senha;
}

function alternarFormAuth(tipo) {
    limparAlerta();
    document.getElementById('card-login').classList.toggle('hidden', tipo !== 'login');
    document.getElementById('card-cadastro').classList.toggle('hidden', tipo !== 'cadastro');
}

async function executarLogin(event) {
    event.preventDefault();
    const email = document.getElementById('login-email').value;
    const senha = document.getElementById('login-senha').value;

    try {
        const resp = await apiFetch('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ email, senha })
        });
        estado.token = resp.token;
        estado.usuario = { id: resp.id, nome: resp.nome, email: resp.email, perfil: resp.perfil };
        localStorage.setItem('ts_token', estado.token);
        localStorage.setItem('ts_usuario', JSON.stringify(estado.usuario));
        document.getElementById('form-login').reset();

        atualizarMenu();
        navegar(resp.perfil === 'ADMIN' ? 'admin' : 'catalogo');
        mostrarAlerta(resp.mensagem || 'Login realizado com sucesso!');
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function executarCadastro(event) {
    event.preventDefault();
    const payload = {
        nome: document.getElementById('cad-nome').value,
        email: document.getElementById('cad-email').value,
        cpf: document.getElementById('cad-cpf').value,
        senha: document.getElementById('cad-senha').value
    };

    try {
        const resp = await apiFetch('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        document.getElementById('form-cadastro').reset();
        alternarFormAuth('login');
        mostrarAlerta(resp.mensagem || 'Cliente cadastrado com sucesso!');
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

// ================= CATÁLOGO PÚBLICO (UC003) =================

function selecionarCategoriaPill(categoria) {
    document.getElementById('filtro-categoria').value = categoria;
    atualizarPillsAtivas(categoria);
    carregarCatalogo();
}

function sincronizarPillECarregar() {
    atualizarPillsAtivas(document.getElementById('filtro-categoria').value);
    carregarCatalogo();
}

function atualizarPillsAtivas(categoria) {
    document.querySelectorAll('.cat-pill').forEach(btn => {
        const alvo = btn.textContent === 'Todas' ? '' : btn.textContent;
        btn.classList.toggle('active', alvo === categoria);
    });
}

function limparFiltrosCatalogo() {
    document.getElementById('filtro-nome').value = '';
    document.getElementById('filtro-categoria').value = '';
    document.getElementById('filtro-ordem').value = 'padrao';
    atualizarPillsAtivas('');
    carregarCatalogo();
}

async function carregarCatalogo() {
    const nome = document.getElementById('filtro-nome').value.trim();
    const categoria = document.getElementById('filtro-categoria').value;
    const params = new URLSearchParams();
    if (nome) params.append('nome', nome);
    if (categoria) params.append('categoria', categoria);

    try {
        const produtos = await apiFetch(`/api/produtos${params.toString() ? '?' + params : ''}`);
        estado.catalogoCache = produtos;
        if (!nome && !categoria) {
            document.getElementById('hero-total-produtos').textContent = produtos.length;
        }
        renderizarCatalogoAtual();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function renderizarCatalogoAtual() {
    const grid = document.getElementById('grid-produtos');
    const ordem = document.getElementById('filtro-ordem').value;
    const lista = [...estado.catalogoCache];

    if (ordem === 'menor-preco') lista.sort((a, b) => a.preco - b.preco);
    if (ordem === 'maior-preco') lista.sort((a, b) => b.preco - a.preco);
    if (ordem === 'nome') lista.sort((a, b) => a.nome.localeCompare(b.nome));

    if (!lista.length) {
        grid.innerHTML = '<div class="card empty-state" style="grid-column:1/-1">Nenhum produto encontrado para os filtros informados.</div>';
        return;
    }

    grid.innerHTML = lista.map(p => {
        let ribbon = '';
        let stockClass = 'stock-ok';
        let stockLabel = `Em estoque (${p.estoque} un.)`;

        if (p.estoque === 0) {
            ribbon = '<span class="card-ribbon ribbon-out">Esgotado</span>';
            stockClass = 'stock-zero';
            stockLabel = 'Produto esgotado';
        } else if (p.estoque <= 3) {
            ribbon = `<span class="card-ribbon ribbon-low">Últimas ${p.estoque} un.</span>`;
            stockClass = 'stock-low';
            stockLabel = `Restam apenas ${p.estoque} un.`;
        }

        const parcela = formatarMoeda(p.preco / 10);

        return `
            <div class="product-card">
                <div class="product-thumb-wrap" onclick="abrirDetalhesProduto(${p.id})">
                    <img class="product-thumb" src="${resolverImagem(p.imagemUrl)}" onerror="this.src='${IMG_PADRAO}'" alt="${p.nome}">
                    ${ribbon}
                </div>
                <div class="product-body">
                    <div>
                        <span class="badge-cat">${p.categoria}</span>
                        <h3 class="mt-8">${p.nome}</h3>
                        <p class="muted product-desc mt-8">${p.descricao}</p>
                    </div>
                    <div>
                        <div class="price-big">${formatarMoeda(p.preco)}</div>
                        <div class="installment-text">ou 10x de ${parcela} sem juros</div>
                        <div class="${stockClass} mt-8">${stockLabel}</div>
                        <button class="btn btn-primary mt-16" style="width:100%" onclick="abrirDetalhesProduto(${p.id})">
                            Ver Detalhes
                        </button>
                    </div>
                </div>
            </div>
        `;
    }).join('');
}

async function abrirDetalhesProduto(id) {
    try {
        const p = await apiFetch(`/api/produtos/${id}`);
        estado.produtoSelecionadoId = p.id;
        document.getElementById('det-nome').textContent = p.nome;
        document.getElementById('det-categoria').textContent = p.categoria;
        document.getElementById('det-descricao').textContent = p.descricao;
        document.getElementById('det-preco').textContent = formatarMoeda(p.preco);
        document.getElementById('det-parcelamento').textContent = `ou 10x de ${formatarMoeda(p.preco / 10)} sem juros`;

        const imgEl = document.getElementById('det-imagem');
        imgEl.src = resolverImagem(p.imagemUrl);
        imgEl.onerror = () => { imgEl.src = IMG_PADRAO; };

        const estEl = document.getElementById('det-estoque');
        estEl.textContent = p.estoque > 0 ? `Disponível: ${p.estoque} un.` : 'Produto esgotado';
        estEl.className = p.estoque > 0 ? (p.estoque <= 3 ? 'stock-low' : 'stock-ok') : 'stock-zero';

        const acaoEl = document.getElementById('det-acao-compra');
        const avisoEl = document.getElementById('det-login-aviso');
        const isCliente = estado.usuario && estado.usuario.perfil === 'CLIENTE';

        if (isCliente && p.estoque > 0) {
            acaoEl.classList.remove('hidden');
            avisoEl.classList.add('hidden');
            document.getElementById('det-qtd').value = 1;
        } else {
            acaoEl.classList.add('hidden');
            avisoEl.classList.toggle('hidden', Boolean(estado.usuario) || p.estoque === 0);
        }

        document.getElementById('modal-detalhes').classList.remove('hidden');
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function adicionarAoCarrinhoDoModal() {
    const quantidade = parseInt(document.getElementById('det-qtd').value, 10);
    try {
        const resp = await apiFetch('/api/carrinho/itens', {
            method: 'POST',
            body: JSON.stringify({ produtoId: estado.produtoSelecionadoId, quantidade })
        });
        fecharModal('modal-detalhes');
        atualizarBadgeCarrinho();
        mostrarAlerta(resp.mensagem || 'Produto adicionado ao carrinho!');
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

// ================= CARRINHO E CHECKOUT COMERCIAL (UC004 / UC005) =================

async function carregarCarrinho() {
    const container = document.getElementById('conteudo-carrinho');
    try {
        const carrinho = await apiFetch('/api/carrinho');
        estado.carrinhoAtual = carrinho;
        atualizarBadgeCarrinho();

        if (!carrinho.itens || !carrinho.itens.length) {
            container.innerHTML = '<div class="empty-state">Seu carrinho está vazio.</div>';
            return;
        }

        const linhas = carrinho.itens.map(item => `
            <tr>
                <td><strong>${item.nomeProduto}</strong><br><small class="muted">Estoque atual: ${item.estoqueDisponivel}</small></td>
                <td>${formatarMoeda(item.precoUnitario)}</td>
                <td>
                    <div class="actions-row">
                        <input type="number" class="input-qtd" id="qtd-item-${item.itemId}" value="${item.quantidade}" min="1">
                        <button class="btn btn-secondary btn-sm" onclick="atualizarItemCarrinho(${item.itemId})">Atualizar</button>
                    </div>
                </td>
                <td><strong>${formatarMoeda(item.subtotal)}</strong></td>
                <td><button class="btn btn-danger btn-sm" onclick="removerItemCarrinho(${item.itemId})">Remover</button></td>
            </tr>
        `).join('');

        container.innerHTML = `
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr><th>Produto</th><th>Preço Unit.</th><th>Quantidade</th><th>Subtotal</th><th>Ação</th></tr>
                    </thead>
                    <tbody>${linhas}</tbody>
                </table>
            </div>
            <div class="cart-footer">
                <div>
                    <span class="muted">Total do Carrinho:</span>
                    <strong class="price-big">${formatarMoeda(carrinho.valorTotal)}</strong>
                    <div class="installment-text">ou até 10x de ${formatarMoeda(carrinho.valorTotal / 10)} sem juros</div>
                </div>
                <button class="btn btn-success" onclick="abrirModalCheckout()">Finalizar Compra</button>
            </div>
        `;
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function atualizarItemCarrinho(itemId) {
    const quantidade = parseInt(document.getElementById(`qtd-item-${itemId}`).value, 10);
    try {
        const resp = await apiFetch(`/api/carrinho/itens/${itemId}`, {
            method: 'PUT',
            body: JSON.stringify({ quantidade })
        });
        mostrarAlerta(resp.mensagem || 'Quantidade atualizada com sucesso!');
        carregarCarrinho();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function removerItemCarrinho(itemId) {
    try {
        const resp = await apiFetch(`/api/carrinho/itens/${itemId}`, { method: 'DELETE' });
        mostrarAlerta(resp.mensagem || 'Item removido do carrinho.');
        carregarCarrinho();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function gerarSvgQrCodePix() {
    const padrao = [
        '1111111010101111111',
        '1000001001001000001',
        '1011101011101011101',
        '1011101000101011101',
        '1011101010001011101',
        '1000001001101000001',
        '1111111010101111111',
        '0000000011010000000',
        '1011011100101101010',
        '0100100011010010101',
        '1101101101101011100',
        '0010010010010100011',
        '1111111010110110101',
        '1000001001001001010',
        '1011101011101110111',
        '1011101000100101001',
        '1011101010111011010',
        '1000001001000100101',
        '1111111011011011011'
    ];
    let rects = '';
    padrao.forEach((linha, y) => {
        for (let x = 0; x < linha.length; x++) {
            if (linha[x] === '1') {
                rects += `<rect x="${x * 5 + 2}" y="${y * 5 + 2}" width="5" height="5" fill="#0f172a"/>`;
            }
        }
    });
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="100%" height="100%">${rects}</svg>`;
}

function abrirModalCheckout() {
    if (!estado.carrinhoAtual || !estado.carrinhoAtual.itens.length) {
        mostrarAlerta('Seu carrinho está vazio.', 'error');
        return;
    }
    const total = Number(estado.carrinhoAtual.valorTotal || 0);
    const qtd = estado.carrinhoAtual.itens.reduce((a, b) => a + b.quantidade, 0);

    document.getElementById('checkout-resumo').innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px">
            <div><strong>Resumo do Carrinho:</strong> ${qtd} unidade(s)</div>
            <div><span class="muted">Total:</span> <strong class="price-big">${formatarMoeda(total)}</strong></div>
        </div>
    `;

    // Monta PIX simulado
    const nomeLoja = (estado.whitelabel.nome || 'TECHSTORE').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 15);
    const valorPix = total.toFixed(2);
    document.getElementById('pix-qrcode').innerHTML = gerarSvgQrCodePix();
    document.getElementById('pix-copia-cola').value =
        `00020126360014BR.GOV.BCB.PIX0114DEMO-${nomeLoja}52040000530398654${valorPix.length.toString().padStart(2, '0')}${valorPix}5802BR5910${nomeLoja}6008BRASILIA6304DEMO`;

    // Monta opções de parcelamento
    const selParcelas = document.getElementById('chk-parcelas');
    selParcelas.innerHTML = Array.from({ length: 10 }, (_, idx) => {
        const n = idx + 1;
        return `<option value="${n}">${n}x de ${formatarMoeda(total / n)} sem juros</option>`;
    }).join('');

    alternarTipoEntrega();
    alternarFormaPagamento();
    document.getElementById('modal-checkout').classList.remove('hidden');
}

function alternarTipoEntrega() {
    const tipo = document.querySelector('input[name="tipoEntrega"]:checked')?.value;
    document.getElementById('bloco-endereco').classList.toggle('hidden', tipo !== 'entrega');
}

function alternarFormaPagamento() {
    const forma = document.querySelector('input[name="formaPagamento"]:checked')?.value;
    document.getElementById('box-pagamento-pix').classList.toggle('hidden', forma !== 'pix');
    document.getElementById('box-pagamento-cartao').classList.toggle('hidden', forma !== 'cartao');
}

async function buscarCepViaCep() {
    const cep = document.getElementById('chk-cep').value.replace(/\D/g, '');
    if (cep.length !== 8) {
        mostrarAlerta('Informe um CEP válido com 8 dígitos.', 'error');
        return;
    }
    try {
        const resp = await fetch(`https://viacep.com.br/ws/${cep}/json/`);
        const dados = await resp.json();
        if (dados.erro) {
            mostrarAlerta('CEP não encontrado no ViaCEP.', 'error');
            return;
        }
        document.getElementById('chk-rua').value = dados.logradouro || '';
        document.getElementById('chk-cidade').value = `${dados.bairro ? dados.bairro + ' - ' : ''}${dados.localidade}/${dados.uf}`;
    } catch {
        mostrarAlerta('Não foi possível consultar o ViaCEP no momento. Preencha manualmente.', 'error');
    }
}

function copiarCodigoPix() {
    const input = document.getElementById('pix-copia-cola');
    input.select();
    navigator.clipboard?.writeText(input.value);
    mostrarAlerta('Código PIX Copia e Cola copiado!');
}

async function confirmarCheckout() {
    try {
        const pedido = await apiFetch('/api/pedidos/checkout', { method: 'POST' });
        fecharModal('modal-checkout');
        atualizarBadgeCarrinho();
        navegar('pedidos');
        mostrarAlerta(`${pedido.mensagem} Número do pedido: #${pedido.id}`);
        verDetalhesPedido(pedido.id, false);
    } catch (e) {
        fecharModal('modal-checkout');
        mostrarAlerta(e.message, 'error');
    }
}

// ================= MEUS PEDIDOS, CANCELAMENTO E COMPROVANTE (UC006 / UC007) =================

async function carregarMeusPedidos() {
    const container = document.getElementById('conteudo-meus-pedidos');
    try {
        const pedidos = await apiFetch('/api/pedidos/meus');
        if (!pedidos.length) {
            container.innerHTML = '<div class="empty-state">Você ainda não realizou nenhum pedido.</div>';
            return;
        }

        const linhas = pedidos.map(p => `
            <tr>
                <td><strong>#${p.id}</strong></td>
                <td>${formatarData(p.dataPedido)}</td>
                <td>${formatarMoeda(p.valorTotal)}</td>
                <td><span class="status-badge status-${p.status}">${p.status}</span></td>
                <td>
                    <div class="actions-row">
                        <button class="btn btn-secondary btn-sm" onclick="verDetalhesPedido(${p.id}, false)">Ver / Comprovante</button>
                        ${p.status === 'CONFIRMADO'
                            ? `<button class="btn btn-danger btn-sm" onclick="abrirModalCancelar(${p.id})">Cancelar</button>`
                            : ''}
                    </div>
                </td>
            </tr>
        `).join('');

        container.innerHTML = `
            <div class="table-responsive">
                <table>
                    <thead><tr><th>Pedido</th><th>Data</th><th>Total</th><th>Status</th><th>Ações</th></tr></thead>
                    <tbody>${linhas}</tbody>
                </table>
            </div>
        `;
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function verDetalhesPedido(id, isAdmin) {
    try {
        const url = isAdmin ? `/api/admin/pedidos/${id}` : `/api/pedidos/${id}`;
        const p = await apiFetch(url);
        document.getElementById('ped-modal-titulo').textContent = `${estado.whitelabel.nome} — Pedido #${p.id}`;

        const itensHtml = p.itens.map(i => `
            <tr>
                <td>${i.nomeProduto}</td>
                <td>${i.quantidade}</td>
                <td>${formatarMoeda(i.precoUnitario)}</td>
                <td>${formatarMoeda(i.subtotal)}</td>
            </tr>
        `).join('');

        document.getElementById('ped-modal-corpo').innerHTML = `
            <p><strong>Cliente:</strong> ${p.nomeCliente} (${p.emailCliente})</p>
            <p><strong>Data:</strong> ${formatarData(p.dataPedido)}</p>
            <p><strong>Status:</strong> <span class="status-badge status-${p.status}">${p.status}</span></p>
            <div class="table-responsive mt-16">
                <table>
                    <thead><tr><th>Produto</th><th>Qtd</th><th>Preço Unit.</th><th>Subtotal</th></tr></thead>
                    <tbody>${itensHtml}</tbody>
                </table>
            </div>
            <p class="mt-16" style="text-align:right;font-size:1.1rem"><strong>Total do Pedido: ${formatarMoeda(p.valorTotal)}</strong></p>
        `;

        const numeroLimpo = (estado.whitelabel.whatsapp || '').replace(/\D/g, '') || '5561999999999';
        const listaTexto = p.itens.map(i => `- ${i.quantidade}x ${i.nomeProduto} (${formatarMoeda(i.subtotal)})`).join('\n');
        const textoWpp = `Olá ${estado.whitelabel.nome}! Segue meu Pedido #${p.id} (${p.status}):\n${listaTexto}\nTotal: ${formatarMoeda(p.valorTotal)}`;
        document.getElementById('btn-pedido-whatsapp').href = `https://wa.me/${numeroLimpo}?text=${encodeURIComponent(textoWpp)}`;

        document.getElementById('modal-pedido').classList.remove('hidden');
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function abrirModalCancelar(pedidoId) {
    estado.pedidoParaCancelarId = pedidoId;
    document.getElementById('cancelar-texto').textContent = `Deseja realmente cancelar o Pedido #${pedidoId}?`;
    document.getElementById('modal-cancelar').classList.remove('hidden');
}

async function confirmarCancelamentoPedido() {
    try {
        const resp = await apiFetch(`/api/pedidos/${estado.pedidoParaCancelarId}/cancelar`, { method: 'PUT' });
        fecharModal('modal-cancelar');
        mostrarAlerta(resp.mensagem || 'Pedido cancelado com sucesso e estoque atualizado.');
        carregarMeusPedidos();
    } catch (e) {
        fecharModal('modal-cancelar');
        mostrarAlerta(e.message, 'error');
    }
}

// ================= PAINEL ADMINISTRATIVO (DASHBOARD, PRODUTOS, PEDIDOS, WHITE-LABEL) =================

function alternarAbaAdmin(aba) {
    const abas = ['dashboard', 'produtos', 'pedidos', 'whitelabel'];
    abas.forEach(item => {
        document.getElementById(`admin-sec-${item}`).classList.toggle('hidden', item !== aba);
        document.getElementById(`tab-admin-${item}`).className = item === aba ? 'btn btn-primary' : 'btn btn-secondary';
    });

    if (aba === 'dashboard') carregarDashboardAdmin();
    if (aba === 'produtos') carregarProdutosAdmin();
    if (aba === 'pedidos') carregarPedidosEVendasAdmin();
    if (aba === 'whitelabel') aplicarWhiteLabel();
}

async function carregarDashboardAdmin() {
    try {
        const [produtos, pedidos, vendas] = await Promise.all([
            apiFetch('/api/admin/produtos'),
            apiFetch('/api/admin/pedidos'),
            apiFetch('/api/admin/vendas')
        ]);

        estado.produtosAdminCache = produtos;

        const qtdVendas = vendas.quantidadeVendas || 0;
        const faturamento = Number(vendas.valorTotalFaturado || 0);
        const ticketMedio = qtdVendas > 0 ? faturamento / qtdVendas : 0;
        const criticos = produtos.filter(p => p.ativo && p.estoque <= 3);

        document.getElementById('dash-faturamento').textContent = formatarMoeda(faturamento);
        document.getElementById('dash-qtd-vendas').textContent = qtdVendas;
        document.getElementById('dash-ticket-medio').textContent = formatarMoeda(ticketMedio);
        document.getElementById('dash-estoque-critico').textContent = criticos.length;

        const listaCriticos = document.getElementById('lista-estoque-critico');
        if (!criticos.length) {
            listaCriticos.innerHTML = '<p class="stock-ok">Todos os produtos ativos estão com estoque saudável.</p>';
        } else {
            listaCriticos.innerHTML = `
                <div class="table-responsive">
                    <table>
                        <thead><tr><th>Produto</th><th>Categoria</th><th>Estoque Atual</th><th>Ação</th></tr></thead>
                        <tbody>
                            ${criticos.map(p => `
                                <tr>
                                    <td><strong>${p.nome}</strong></td>
                                    <td>${p.categoria}</td>
                                    <td><span class="${p.estoque === 0 ? 'stock-zero' : 'stock-low'}">${p.estoque} un.</span></td>
                                    <td><button class="btn btn-warning btn-sm" onclick="abrirModalEstoquePorId(${p.id})">Repor Estoque</button></td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            `;
        }

        renderizarGraficosDashboard(produtos, pedidos);
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function renderizarGraficosDashboard(produtos, pedidos) {
    if (typeof Chart === 'undefined') return;

    // 1. Estoque por Categoria
    const porCat = {};
    produtos.filter(p => p.ativo).forEach(p => {
        porCat[p.categoria] = (porCat[p.categoria] || 0) + p.estoque;
    });

    if (estado.chartCategorias) estado.chartCategorias.destroy();
    const ctxCat = document.getElementById('chart-categorias');
    estado.chartCategorias = new Chart(ctxCat, {
        type: 'bar',
        data: {
            labels: Object.keys(porCat),
            datasets: [{
                label: 'Unidades em Estoque',
                data: Object.values(porCat),
                backgroundColor: estado.whitelabel.cor || '#2563eb',
                borderRadius: 6
            }]
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } }
    });

    // 2. Pedidos por Status
    const contagemStatus = { CONFIRMADO: 0, ENVIADO: 0, ENTREGUE: 0, CANCELADO: 0 };
    pedidos.forEach(p => { contagemStatus[p.status] = (contagemStatus[p.status] || 0) + 1; });

    if (estado.chartStatus) estado.chartStatus.destroy();
    const ctxSt = document.getElementById('chart-status');
    estado.chartStatus = new Chart(ctxSt, {
        type: 'doughnut',
        data: {
            labels: ['Confirmado', 'Enviado', 'Entregue', 'Cancelado'],
            datasets: [{
                data: [contagemStatus.CONFIRMADO, contagemStatus.ENVIADO, contagemStatus.ENTREGUE, contagemStatus.CANCELADO],
                backgroundColor: ['#3b82f6', '#f59e0b', '#16a34a', '#ef4444']
            }]
        },
        options: { responsive: true, maintainAspectRatio: false }
    });
}

async function carregarProdutosAdmin() {
    const nome = document.getElementById('admin-filtro-nome').value.trim();
    const status = document.getElementById('admin-filtro-status').value;
    const params = new URLSearchParams();
    if (nome) params.append('nome', nome);
    if (status !== '') params.append('ativo', status);

    const container = document.getElementById('tabela-produtos-admin');
    try {
        const produtos = await apiFetch(`/api/admin/produtos${params.toString() ? '?' + params : ''}`);
        estado.produtosAdminCache = produtos;

        if (!produtos.length) {
            container.innerHTML = '<div class="empty-state">Nenhum produto cadastrado para o filtro informado.</div>';
            return;
        }

        const linhas = produtos.map(p => `
            <tr>
                <td><img class="mini-thumb" src="${resolverImagem(p.imagemUrl)}" onerror="this.src='${IMG_PADRAO}'" alt=""></td>
                <td>#${p.id}</td>
                <td><strong>${p.nome}</strong></td>
                <td>${p.categoria}</td>
                <td>${formatarMoeda(p.preco)}</td>
                <td><strong class="${p.estoque <= 3 ? 'text-danger' : ''}">${p.estoque}</strong></td>
                <td><span class="status-badge ${p.ativo ? 'status-ATIVO' : 'status-INATIVO'}">${p.ativo ? 'Ativo' : 'Inativo'}</span></td>
                <td>
                    <div class="actions-row">
                        <button class="btn btn-secondary btn-sm" onclick="abrirModalProdutoPorId(${p.id})">Editar</button>
                        <button class="btn btn-warning btn-sm" onclick="abrirModalEstoquePorId(${p.id})">Estoque</button>
                        ${p.ativo
                            ? `<button class="btn btn-danger btn-sm" onclick="inativarProdutoAdmin(${p.id})">Inativar</button>`
                            : `<button class="btn btn-success btn-sm" onclick="reativarProdutoAdmin(${p.id})">Reativar</button>`}
                    </div>
                </td>
            </tr>
        `).join('');

        container.innerHTML = `
            <table>
                <thead><tr><th>Foto</th><th>ID</th><th>Nome</th><th>Categoria</th><th>Preço</th><th>Estoque</th><th>Status</th><th>Ações</th></tr></thead>
                <tbody>${linhas}</tbody>
            </table>
        `;
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function abrirModalProdutoPorId(id) {
    const produto = estado.produtosAdminCache.find(p => p.id === id);
    abrirModalProduto(produto || null);
}

function abrirModalProduto(produto = null) {
    document.getElementById('form-produto-admin').reset();
    document.getElementById('upload-status').textContent = 'Ou cole uma URL direta abaixo:';

    if (produto) {
        document.getElementById('prod-admin-titulo').textContent = `Editar Produto #${produto.id}`;
        document.getElementById('prod-id').value = produto.id;
        document.getElementById('prod-nome').value = produto.nome;
        document.getElementById('prod-descricao').value = produto.descricao;
        document.getElementById('prod-categoria').value = produto.categoria;
        document.getElementById('prod-preco').value = produto.preco;
        document.getElementById('prod-estoque').value = produto.estoque;
        document.getElementById('prod-imagem-url').value = produto.imagemUrl || '';
        document.getElementById('prod-img-preview').src = resolverImagem(produto.imagemUrl);
    } else {
        document.getElementById('prod-admin-titulo').textContent = 'Novo Produto';
        document.getElementById('prod-id').value = '';
        document.getElementById('prod-imagem-url').value = '';
        document.getElementById('prod-img-preview').src = IMG_PADRAO;
    }
    document.getElementById('modal-produto-admin').classList.remove('hidden');
}

function atualizarPreviewImagemUrl() {
    const url = document.getElementById('prod-imagem-url').value.trim();
    const prev = document.getElementById('prod-img-preview');
    prev.src = url || IMG_PADRAO;
    prev.onerror = () => { prev.src = IMG_PADRAO; };
}

async function enviarImagemProduto(event) {
    const arquivo = event.target.files?.[0];
    if (!arquivo) return;

    const statusEl = document.getElementById('upload-status');
    statusEl.textContent = 'Enviando imagem...';

    const formData = new FormData();
    formData.append('arquivo', arquivo);

    try {
        const resp = await apiFetch('/api/admin/produtos/upload-imagem', {
            method: 'POST',
            body: formData
        });
        document.getElementById('prod-imagem-url').value = resp.imagemUrl;
        document.getElementById('prod-img-preview').src = resp.imagemUrl;
        statusEl.textContent = 'Imagem enviada e vinculada com sucesso!';
    } catch (e) {
        statusEl.textContent = 'Erro no upload: ' + e.message;
        mostrarAlerta(e.message, 'error');
    }
}

async function salvarProdutoAdmin(event) {
    event.preventDefault();
    const id = document.getElementById('prod-id').value;
    const payload = {
        nome: document.getElementById('prod-nome').value,
        descricao: document.getElementById('prod-descricao').value,
        categoria: document.getElementById('prod-categoria').value,
        preco: parseFloat(document.getElementById('prod-preco').value),
        estoque: parseInt(document.getElementById('prod-estoque').value, 10),
        imagemUrl: document.getElementById('prod-imagem-url').value.trim() || null
    };

    try {
        const url = id ? `/api/admin/produtos/${id}` : '/api/admin/produtos';
        const method = id ? 'PUT' : 'POST';
        const resp = await apiFetch(url, { method, body: JSON.stringify(payload) });
        fecharModal('modal-produto-admin');
        mostrarAlerta(resp.mensagem);
        carregarProdutosAdmin();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

function abrirModalEstoquePorId(id) {
    const p = estado.produtosAdminCache.find(item => item.id === id);
    if (!p) return;
    document.getElementById('est-prod-id').value = p.id;
    document.getElementById('est-prod-nome').textContent = `Produto: ${p.nome} (Saldo atual: ${p.estoque})`;
    document.getElementById('est-novo-valor').value = p.estoque;
    document.getElementById('modal-estoque-admin').classList.remove('hidden');
}

async function confirmarAtualizacaoEstoque(event) {
    event.preventDefault();
    const id = document.getElementById('est-prod-id').value;
    const estoque = parseInt(document.getElementById('est-novo-valor').value, 10);
    try {
        const resp = await apiFetch(`/api/admin/produtos/${id}/estoque`, {
            method: 'PATCH',
            body: JSON.stringify({ estoque })
        });
        fecharModal('modal-estoque-admin');
        mostrarAlerta(resp.mensagem || 'Estoque atualizado com sucesso!');
        if (!document.getElementById('admin-sec-dashboard').classList.contains('hidden')) {
            carregarDashboardAdmin();
        } else {
            carregarProdutosAdmin();
        }
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function inativarProdutoAdmin(id) {
    if (!confirm('Deseja inativar este produto? Ele deixará de aparecer para compra, preservando o histórico de pedidos.')) return;
    try {
        const resp = await apiFetch(`/api/admin/produtos/${id}`, { method: 'DELETE' });
        mostrarAlerta(resp.mensagem || 'Produto inativado com sucesso!');
        carregarProdutosAdmin();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function reativarProdutoAdmin(id) {
    try {
        const resp = await apiFetch(`/api/admin/produtos/${id}/reativar`, { method: 'PATCH' });
        mostrarAlerta(resp.mensagem || 'Produto reativado com sucesso!');
        carregarProdutosAdmin();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function carregarPedidosEVendasAdmin() {
    const container = document.getElementById('tabela-pedidos-admin');
    try {
        const [pedidos, vendas] = await Promise.all([
            apiFetch('/api/admin/pedidos'),
            apiFetch('/api/admin/vendas')
        ]);

        document.getElementById('stat-qtd-vendas').textContent = vendas.quantidadeVendas;
        document.getElementById('stat-total-faturado').textContent = formatarMoeda(vendas.valorTotalFaturado);

        if (!pedidos.length) {
            container.innerHTML = '<div class="empty-state">Nenhum pedido registrado na loja.</div>';
            return;
        }

        const linhas = pedidos.map(p => {
            let acaoStatus = '<span class="muted">Encerrado</span>';
            if (p.status === 'CONFIRMADO') {
                acaoStatus = `<button class="btn btn-warning btn-sm" onclick="avancarStatusPedido(${p.id}, 'ENVIADO')">Marcar ENVIADO</button>`;
            } else if (p.status === 'ENVIADO') {
                acaoStatus = `<button class="btn btn-success btn-sm" onclick="avancarStatusPedido(${p.id}, 'ENTREGUE')">Marcar ENTREGUE</button>`;
            }

            return `
                <tr>
                    <td><strong>#${p.id}</strong></td>
                    <td>${p.nomeCliente}<br><small class="muted">${p.emailCliente}</small></td>
                    <td>${formatarData(p.dataPedido)}</td>
                    <td>${formatarMoeda(p.valorTotal)}</td>
                    <td><span class="status-badge status-${p.status}">${p.status}</span></td>
                    <td>
                        <div class="actions-row">
                            <button class="btn btn-secondary btn-sm" onclick="verDetalhesPedido(${p.id}, true)">Ver / Comprovante</button>
                            ${acaoStatus}
                        </div>
                    </td>
                </tr>
            `;
        }).join('');

        container.innerHTML = `
            <table>
                <thead><tr><th>Pedido</th><th>Cliente</th><th>Data</th><th>Total</th><th>Status</th><th>Ações</th></tr></thead>
                <tbody>${linhas}</tbody>
            </table>
        `;
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

async function avancarStatusPedido(id, novoStatus) {
    try {
        const resp = await apiFetch(`/api/admin/pedidos/${id}/status`, {
            method: 'PATCH',
            body: JSON.stringify({ status: novoStatus })
        });
        mostrarAlerta(resp.mensagem || 'Status do pedido atualizado com sucesso!');
        carregarPedidosEVendasAdmin();
    } catch (e) {
        mostrarAlerta(e.message, 'error');
    }
}

// INICIALIZAÇÃO
document.addEventListener('DOMContentLoaded', () => {
    aplicarWhiteLabel();
    atualizarMenu();
    navegar('catalogo');
});