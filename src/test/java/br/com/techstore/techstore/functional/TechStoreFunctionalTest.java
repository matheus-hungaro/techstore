package br.com.techstore.techstore.functional;

import br.com.techstore.techstore.dto.*;
import br.com.techstore.techstore.model.*;
import br.com.techstore.techstore.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TechStoreFunctionalTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ProdutoRepository produtoRepository;
    @Autowired private CarrinhoRepository carrinhoRepository;
    @Autowired private PedidoRepository pedidoRepository;

    private Usuario admin;
    private Usuario cliente1;
    private Usuario cliente2;
    private Produto notebook;
    private Produto mouse;
    private Produto tecladoSemEstoque;
    private Produto monitorInativo;

    @BeforeEach
    void prepararMassaDeDados() {
        pedidoRepository.deleteAll();
        carrinhoRepository.deleteAll();
        produtoRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = usuarioRepository.save(new Usuario("Administrador", "admin@techstore.com", "00000000000",
                passwordEncoder.encode("Admin@123"), PerfilUsuario.ADMIN));
        cliente1 = usuarioRepository.save(new Usuario("Cliente 1", "cliente1@techstore.com", "11122233344",
                passwordEncoder.encode("Cliente@123"), PerfilUsuario.CLIENTE));
        cliente2 = usuarioRepository.save(new Usuario("Cliente 2", "cliente2@techstore.com", "55566677788",
                passwordEncoder.encode("Cliente@123"), PerfilUsuario.CLIENTE));

        notebook = produtoRepository.save(new Produto("Notebook Gamer X15", "Intel i7 16GB", "Notebooks",
                new BigDecimal("4500.00"), 5, true));
        mouse = produtoRepository.save(new Produto("Mouse Óptico RGB", "12000 DPI", "Periféricos",
                new BigDecimal("149.90"), 10, true));
        tecladoSemEstoque = produtoRepository.save(new Produto("Teclado Sem Estoque", "Mecânico ABNT2", "Periféricos",
                new BigDecimal("250.00"), 0, true));
        monitorInativo = produtoRepository.save(new Produto("Monitor Descontinuado", "LED 24 pol", "Monitores",
                new BigDecimal("900.00"), 3, false));
    }

    private String obterToken(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, senha))))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse auth = objectMapper.readValue(result.getResponse().getContentAsString(), AuthResponse.class);
        return "Bearer " + auth.token();
    }

    // ==================== UC001: CADASTRAR CLIENTE ====================

    @Test
    @Order(1)
    @DisplayName("CT001 - Cadastrar cliente com dados válidos e hash BCrypt")
    void ct001_cadastrarClienteComSucesso() throws Exception {
        RegisterRequest req = new RegisterRequest("João Silva", "joao@email.com", "12345678901", "Senha@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.mensagem").value("Cliente cadastrado com sucesso!"));

        Usuario salvo = usuarioRepository.findByEmail("joao@email.com").orElseThrow();
        assertNotEquals("Senha@123", salvo.getSenha());
        assertTrue(salvo.getSenha().startsWith("$2"));
    }

    @Test
    @Order(2)
    @DisplayName("CT002 - Tentar cadastrar cliente com campos obrigatórios ausentes ou inválidos")
    void ct002_cadastrarClienteDadosInvalidos() throws Exception {
        RegisterRequest req = new RegisterRequest("", "emailinvalido", "", "123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalhes").isNotEmpty());

        assertEquals(3, usuarioRepository.count());
    }

    @Test
    @Order(3)
    @DisplayName("CT003 - Tentar cadastrar cliente com e-mail ou CPF já cadastrado")
    void ct003_cadastrarClienteDuplicado() throws Exception {
        RegisterRequest req = new RegisterRequest("Outro Nome", "cliente1@techstore.com", "11122233344", "Senha@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou CPF já cadastrado no sistema."));
    }

    // ==================== UC002: EFETUAR LOGIN ====================

    @Test
    @Order(4)
    @DisplayName("CT004 - Login de cliente com credenciais válidas")
    void ct004_loginClienteValido() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("cliente1@techstore.com", "Cliente@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"));
    }

    @Test
    @Order(5)
    @DisplayName("CT005 - Login de administrador com credenciais válidas")
    void ct005_loginAdminValido() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@techstore.com", "Admin@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.perfil").value("ADMIN"));
    }

    @Test
    @Order(6)
    @DisplayName("CT006 - Tentativa de login com e-mail inexistente ou senha incorreta")
    void ct006_loginCredenciaisInvalidas() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("cliente1@techstore.com", "SenhaErrada"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
    }

    @Test
    @Order(7)
    @DisplayName("CT007 - Tentativa de login com campos obrigatórios em branco")
    void ct007_loginCamposEmBranco() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Informe e-mail e senha para entrar."));
    }

    // ==================== UC003: CONSULTAR E VISUALIZAR PRODUTOS ====================

    @Test
    @Order(8)
    @DisplayName("CT008 - Listar produtos ativos e visualizar detalhes de produto ativo")
    void ct008_listarAtivosEDetalhes() throws Exception {
        mockMvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].nome", not(hasItem("Monitor Descontinuado"))));

        mockMvc.perform(get("/api/produtos/" + notebook.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Notebook Gamer X15"))
                .andExpect(jsonPath("$.preco").value(4500.00))
                .andExpect(jsonPath("$.estoque").value(5));
    }

    @Test
    @Order(9)
    @DisplayName("CT009 - Pesquisar produtos ativos por nome e categoria")
    void ct009_pesquisarProdutosPorNomeECategoria() throws Exception {
        mockMvc.perform(get("/api/produtos")
                        .param("nome", "Mouse")
                        .param("categoria", "Periféricos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Mouse Óptico RGB"));

        mockMvc.perform(get("/api/produtos").param("nome", "PlacaInexistenteXYZ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @Order(10)
    @DisplayName("CT010 - Verificar ocultação e bloqueio de acesso a produto inativo")
    void ct010_bloquearProdutoInativoNaAreaDoCliente() throws Exception {
        mockMvc.perform(get("/api/produtos/" + monitorInativo.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Produto indisponível ou não encontrado."));
    }

    // ==================== UC004: GERENCIAR CARRINHO DE COMPRAS ====================

    @Test
    @Order(11)
    @DisplayName("CT011 - Adicionar produto ativo ao carrinho dentro do estoque disponível")
    void ct011_adicionarProdutoAoCarrinho() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorTotal").value(299.80))
                .andExpect(jsonPath("$.mensagem").value("Produto adicionado ao carrinho!"));
    }

    @Test
    @Order(12)
    @DisplayName("CT012 - Tentar adicionar produto com quantidade maior que estoque ou <= 0")
    void ct012_bloquearQuantidadeExcedenteOuInvalida() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(notebook.getId(), 8))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Quantidade solicitada excede o estoque disponível."));

        mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(notebook.getId(), 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A quantidade deve ser maior que zero."));
    }

    @Test
    @Order(13)
    @DisplayName("CT013 - Tentar adicionar produto inativo ou com estoque zerado ao carrinho")
    void ct013_bloquearProdutoInativoOuEstoqueZeroNoCarrinho() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(monitorInativo.getId(), 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Produto indisponível para compra."));

        mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(tecladoSemEstoque.getId(), 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Produto indisponível para compra."));
    }

    @Test
    @Order(14)
    @DisplayName("CT014 - Alterar quantidade de item no carrinho dentro do estoque")
    void ct014_alterarQuantidadeItemCarrinho() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        MvcResult addRes = mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 2))))
                .andReturn();
        CarrinhoResponse carrinho = objectMapper.readValue(addRes.getResponse().getContentAsString(), CarrinhoResponse.class);
        Long itemId = carrinho.itens().get(0).itemId();

        mockMvc.perform(put("/api/carrinho/itens/" + itemId)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarItemCarrinhoRequest(4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorTotal").value(599.60))
                .andExpect(jsonPath("$.mensagem").value("Quantidade atualizada com sucesso!"));
    }

    @Test
    @Order(15)
    @DisplayName("CT015 - Remover item do carrinho e verificar recálculo do total")
    void ct015_removerItemDoCarrinho() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        MvcResult addRes = mockMvc.perform(post("/api/carrinho/itens")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 2))))
                .andReturn();
        CarrinhoResponse carrinho = objectMapper.readValue(addRes.getResponse().getContentAsString(), CarrinhoResponse.class);
        Long itemId = carrinho.itens().get(0).itemId();

        mockMvc.perform(delete("/api/carrinho/itens/" + itemId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorTotal").value(0))
                .andExpect(jsonPath("$.itens", hasSize(0)))
                .andExpect(jsonPath("$.mensagem").value("Item removido do carrinho."));
    }

    // ==================== UC005: FINALIZAR COMPRA (CHECKOUT) ====================

    @Test
    @Order(16)
    @DisplayName("CT016 - Finalizar compra com sucesso, baixar estoque e esvaziar carrinho")
    void ct016_checkoutComSucesso() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(notebook.getId(), 1))));
        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 2))));

        mockMvc.perform(post("/api/pedidos/checkout")
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"))
                .andExpect(jsonPath("$.valorTotal").value(4799.80))
                .andExpect(jsonPath("$.mensagem").value("Pedido confirmado com sucesso!"));

        assertEquals(4, produtoRepository.findById(notebook.getId()).orElseThrow().getEstoque());
        assertEquals(8, produtoRepository.findById(mouse.getId()).orElseThrow().getEstoque());
        assertTrue(carrinhoRepository.findByUsuarioId(cliente1.getId()).orElseThrow().getItens().isEmpty());
    }

    @Test
    @Order(17)
    @DisplayName("CT017 - Tentar finalizar compra com carrinho vazio")
    void ct017_checkoutCarrinhoVazio() throws Exception {
        String token = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(post("/api/pedidos/checkout")
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Seu carrinho está vazio."));
    }

    @Test
    @Order(18)
    @DisplayName("CT018 - Falha no checkout por estoque insuficiente em um item (rollback total)")
    void ct018_checkoutRollbackEstoqueInsuficiente() throws Exception {
        String tokenCliente = obterToken("cliente1@techstore.com", "Cliente@123");
        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", tokenCliente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(notebook.getId(), 1))));
        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", tokenCliente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 5))));

        // Admin reduz estoque do Mouse para 2 antes da confirmação
        mockMvc.perform(patch("/api/admin/produtos/" + mouse.getId() + "/estoque")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EstoqueRequest(2))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/pedidos/checkout")
                        .header("Authorization", tokenCliente))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Compra não concluída: estoque insuficiente para o produto Mouse Óptico RGB."));

        // Comprova rollback atômico: Notebook não sofreu baixa parcial
        assertEquals(5, produtoRepository.findById(notebook.getId()).orElseThrow().getEstoque());
        assertEquals(2, produtoRepository.findById(mouse.getId()).orElseThrow().getEstoque());
        assertEquals(0, pedidoRepository.count());
    }

    @Test
    @Order(19)
    @DisplayName("CT019 - Falha no checkout por produto inativado no carrinho (rollback total)")
    void ct019_checkoutRollbackProdutoInativo() throws Exception {
        String tokenCliente = obterToken("cliente1@techstore.com", "Cliente@123");
        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", tokenCliente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(notebook.getId(), 1))));
        mockMvc.perform(post("/api/carrinho/itens").header("Authorization", tokenCliente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdicionarItemCarrinhoRequest(mouse.getId(), 1))));

        // Admin inativa Mouse antes do checkout
        mockMvc.perform(delete("/api/admin/produtos/" + mouse.getId())
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/pedidos/checkout")
                        .header("Authorization", tokenCliente))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Compra não concluída: existe produto inativo no carrinho."));

        assertEquals(5, produtoRepository.findById(notebook.getId()).orElseThrow().getEstoque());
        assertEquals(0, pedidoRepository.count());
    }

    // ==================== UC006: CONSULTAR PEDIDOS DO CLIENTE ====================

    @Test
    @Order(20)
    @DisplayName("CT020 - Cliente consulta seus próprios pedidos e visualiza detalhes")
    void ct020_clienteConsultaPropriosPedidos() throws Exception {
        Pedido pedidoC1 = new Pedido(cliente1, new BigDecimal("4500.00"));
        pedidoC1.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        pedidoC1 = pedidoRepository.save(pedidoC1);

        String tokenC1 = obterToken("cliente1@techstore.com", "Cliente@123");
        mockMvc.perform(get("/api/pedidos/meus").header("Authorization", tokenC1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pedidoC1.getId()));

        mockMvc.perform(get("/api/pedidos/" + pedidoC1.getId()).header("Authorization", tokenC1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens", hasSize(1)));

        String tokenC2 = obterToken("cliente2@techstore.com", "Cliente@123");
        mockMvc.perform(get("/api/pedidos/meus").header("Authorization", tokenC2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @Order(21)
    @DisplayName("CT021 - Cliente tenta consultar pedido pertencente a outro cliente (HTTP 403)")
    void ct021_bloquearConsultaPedidoDeTerceiro() throws Exception {
        Pedido pedidoC1 = new Pedido(cliente1, new BigDecimal("4500.00"));
        pedidoC1.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        pedidoC1 = pedidoRepository.save(pedidoC1);

        String tokenC2 = obterToken("cliente2@techstore.com", "Cliente@123");
        mockMvc.perform(get("/api/pedidos/" + pedidoC1.getId())
                        .header("Authorization", tokenC2))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Acesso negado: você só pode consultar seus próprios pedidos."));
    }

    // ==================== UC007: CANCELAR PEDIDO ====================

    @Test
    @Order(22)
    @DisplayName("CT022 - Cancelar pedido CONFIRMADO e validar reposição de estoque")
    void ct022_cancelarPedidoConfirmadoEReporEstoque() throws Exception {
        Pedido pedido = new Pedido(cliente1, new BigDecimal("4799.80"));
        pedido.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        pedido.adicionarItem(new ItemPedido(mouse, 2, new BigDecimal("149.90")));
        pedido = pedidoRepository.save(pedido);

        String tokenC1 = obterToken("cliente1@techstore.com", "Cliente@123");
        mockMvc.perform(put("/api/pedidos/" + pedido.getId() + "/cancelar")
                        .header("Authorization", tokenC1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.mensagem").value("Pedido cancelado com sucesso e estoque atualizado."));

        assertEquals(6, produtoRepository.findById(notebook.getId()).orElseThrow().getEstoque());
        assertEquals(12, produtoRepository.findById(mouse.getId()).orElseThrow().getEstoque());
    }

    @Test
    @Order(23)
    @DisplayName("CT023 - Tentar cancelar pedido com status ENVIADO ou ENTREGUE")
    void ct023_bloquearCancelamentoStatusEnviadoOuEntregue() throws Exception {
        Pedido pedidoEnv = new Pedido(cliente1, new BigDecimal("4500.00"));
        pedidoEnv.setStatus(StatusPedido.ENVIADO);
        pedidoEnv.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        pedidoEnv = pedidoRepository.save(pedidoEnv);

        String tokenC1 = obterToken("cliente1@techstore.com", "Cliente@123");
        mockMvc.perform(put("/api/pedidos/" + pedidoEnv.getId() + "/cancelar")
                        .header("Authorization", tokenC1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Não é possível cancelar um pedido com status ENVIADO."));

        assertEquals(5, produtoRepository.findById(notebook.getId()).orElseThrow().getEstoque());
    }

    @Test
    @Order(24)
    @DisplayName("CT024 - Tentar cancelar pedido pertencente a outro cliente (HTTP 403)")
    void ct024_bloquearCancelamentoDeTerceiro() throws Exception {
        Pedido pedidoC1 = new Pedido(cliente1, new BigDecimal("4500.00"));
        pedidoC1.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        pedidoC1 = pedidoRepository.save(pedidoC1);

        String tokenC2 = obterToken("cliente2@techstore.com", "Cliente@123");
        mockMvc.perform(put("/api/pedidos/" + pedidoC1.getId() + "/cancelar")
                        .header("Authorization", tokenC2))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Acesso negado: não é permitido cancelar pedidos de outros clientes."));
    }

    // ==================== UC008: GERENCIAR PRODUTOS E ESTOQUE ====================

    @Test
    @Order(25)
    @DisplayName("CT025 - Administrador cadastra novo produto com dados válidos")
    void ct025_adminCadastraProdutoValido() throws Exception {
        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");
        ProdutoRequest req = new ProdutoRequest("SSD NVMe 1TB", "PCIe 4.0", "Armazenamento", new BigDecimal("489.90"), 15);

        mockMvc.perform(post("/api/admin/produtos")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.mensagem").value("Produto cadastrado com sucesso!"));
    }

    @Test
    @Order(26)
    @DisplayName("CT026 - Administrador consulta, edita dados e atualiza estoque de produto")
    void ct026_adminConsultaEditaEAtualizaEstoque() throws Exception {
        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        mockMvc.perform(get("/api/admin/produtos").header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        ProdutoRequest editReq = new ProdutoRequest("Mouse Óptico RGB Pro", "16000 DPI", "Periféricos", new BigDecimal("199.90"), 10);
        mockMvc.perform(put("/api/admin/produtos/" + mouse.getId())
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem").value("Produto atualizado com sucesso!"));

        mockMvc.perform(patch("/api/admin/produtos/" + mouse.getId() + "/estoque")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EstoqueRequest(20))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estoque").value(20))
                .andExpect(jsonPath("$.mensagem").value("Estoque atualizado com sucesso!"));
    }

    @Test
    @Order(27)
    @DisplayName("CT027 - Administrador inativa produto (exclusão lógica) preservando histórico")
    void ct027_adminInativaProdutoPreservandoHistorico() throws Exception {
        Pedido pedido = new Pedido(cliente1, new BigDecimal("149.90"));
        pedido.adicionarItem(new ItemPedido(mouse, 1, new BigDecimal("149.90")));
        pedido = pedidoRepository.save(pedido);

        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");
        mockMvc.perform(delete("/api/admin/produtos/" + mouse.getId())
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.mensagem").value("Produto inativado com sucesso!"));

        // Histórico de pedido permanece íntegro e produto some do catálogo público
        assertTrue(pedidoRepository.findById(pedido.getId()).isPresent());
        mockMvc.perform(get("/api/produtos/" + mouse.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(28)
    @DisplayName("CT028 - Tentar cadastrar/atualizar produto com dados inválidos ou estoque negativo")
    void ct028_adminValidaDadosInvalidosEEstoqueNegativo() throws Exception {
        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        ProdutoRequest invalido = new ProdutoRequest("", "Desc", "Cat", new BigDecimal("-50.00"), 5);
        mockMvc.perform(post("/api/admin/produtos")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/admin/produtos/" + notebook.getId() + "/estoque")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EstoqueRequest(-3))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A quantidade em estoque não pode ser negativa."));
    }

    @Test
    @Order(29)
    @DisplayName("CT029 - Cliente comum tenta acessar gestão administrativa de produtos/estoque (HTTP 403)")
    void ct029_clienteBloqueadoEmAdminProdutos() throws Exception {
        String tokenC1 = obterToken("cliente1@techstore.com", "Cliente@123");
        ProdutoRequest req = new ProdutoRequest("Produto Invasor", "Desc", "Cat", new BigDecimal("100.00"), 5);

        mockMvc.perform(post("/api/admin/produtos")
                        .header("Authorization", tokenC1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Acesso restrito a administradores."));

        mockMvc.perform(patch("/api/admin/produtos/" + notebook.getId() + "/estoque")
                        .header("Authorization", tokenC1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EstoqueRequest(50))))
                .andExpect(status().isForbidden());
    }

    // ==================== UC009: GERENCIAR PEDIDOS E CONSULTAR VENDAS ====================

    @Test
    @Order(30)
    @DisplayName("CT030 - Administrador consulta pedidos, atualiza status e consulta vendas realizadas")
    void ct030_adminGerenciaPedidosEConsultaVendas() throws Exception {
        Pedido valido = new Pedido(cliente1, new BigDecimal("4799.80"));
        valido.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        valido = pedidoRepository.save(valido);

        Pedido cancelado = new Pedido(cliente2, new BigDecimal("299.80"));
        cancelado.setStatus(StatusPedido.CANCELADO);
        cancelado.adicionarItem(new ItemPedido(mouse, 2, new BigDecimal("149.90")));
        pedidoRepository.save(cancelado);

        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        mockMvc.perform(get("/api/admin/pedidos").header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(patch("/api/admin/pedidos/" + valido.getId() + "/status")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarStatusPedidoRequest(StatusPedido.ENVIADO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENVIADO"));

        mockMvc.perform(patch("/api/admin/pedidos/" + valido.getId() + "/status")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarStatusPedidoRequest(StatusPedido.ENTREGUE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREGUE"))
                .andExpect(jsonPath("$.mensagem").value("Status do pedido atualizado com sucesso!"));

        // Vendas realizadas deve somar apenas o pedido válido (4799.80), ignorando o cancelado (299.80)
        mockMvc.perform(get("/api/admin/vendas").header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeVendas").value(1))
                .andExpect(jsonPath("$.valorTotalFaturado").value(4799.80));
    }

    @Test
    @Order(31)
    @DisplayName("CT031 - Administrador tenta alterar status de pedido já CANCELADO ou ENTREGUE")
    void ct031_adminBloqueadoEmTransicaoInvalidaDeStatus() throws Exception {
        Pedido cancelado = new Pedido(cliente1, new BigDecimal("149.90"));
        cancelado.setStatus(StatusPedido.CANCELADO);
        cancelado.adicionarItem(new ItemPedido(mouse, 1, new BigDecimal("149.90")));
        cancelado = pedidoRepository.save(cancelado);

        Pedido entregue = new Pedido(cliente1, new BigDecimal("4500.00"));
        entregue.setStatus(StatusPedido.ENTREGUE);
        entregue.adicionarItem(new ItemPedido(notebook, 1, new BigDecimal("4500.00")));
        entregue = pedidoRepository.save(entregue);

        String tokenAdmin = obterToken("admin@techstore.com", "Admin@123");

        mockMvc.perform(patch("/api/admin/pedidos/" + cancelado.getId() + "/status")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarStatusPedidoRequest(StatusPedido.ENVIADO))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Transição de status não permitida para este pedido."));

        mockMvc.perform(patch("/api/admin/pedidos/" + entregue.getId() + "/status")
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AtualizarStatusPedidoRequest(StatusPedido.CONFIRMADO))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Transição de status não permitida para este pedido."));
    }

    @Test
    @Order(32)
    @DisplayName("CT032 - Cliente comum tenta acessar pedidos gerais ou vendas realizadas (HTTP 403)")
    void ct032_clienteBloqueadoEmAdminPedidosEVendas() throws Exception {
        String tokenC1 = obterToken("cliente1@techstore.com", "Cliente@123");

        mockMvc.perform(get("/api/admin/pedidos").header("Authorization", tokenC1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Acesso restrito a administradores."));

        mockMvc.perform(get("/api/admin/vendas").header("Authorization", tokenC1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Acesso restrito a administradores."));
    }
}