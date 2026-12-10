package br.com.techstore.techstore.config;

import br.com.techstore.techstore.model.PerfilUsuario;
import br.com.techstore.techstore.model.Produto;
import br.com.techstore.techstore.model.Usuario;
import br.com.techstore.techstore.repository.ProdutoRepository;
import br.com.techstore.techstore.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final ProdutoRepository produtoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UsuarioRepository usuarioRepository,
                      ProdutoRepository produtoRepository,
                      PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.produtoRepository = produtoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        criarUsuarioSeNaoExistir("Administrador TechStore", "admin@techstore.com", "00000000000", "Admin@123", PerfilUsuario.ADMIN);
        criarUsuarioSeNaoExistir("Cliente Testador 1", "cliente1@techstore.com", "11122233344", "Cliente@123", PerfilUsuario.CLIENTE);
        criarUsuarioSeNaoExistir("Cliente Testador 2", "cliente2@techstore.com", "55566677788", "Cliente@123", PerfilUsuario.CLIENTE);

        List<Produto> catalogoInicial = List.of(
                // Itens base de teste
                new Produto("Notebook Gamer X15", "Notebook 15.6 polegadas, Intel i7, 16GB RAM, SSD 512GB, RTX 4060", "Notebooks", new BigDecimal("4500.00"), 5, true, "/img/produtos/notebook.svg"),
                new Produto("Mouse Óptico RGB", "Mouse gamer ergonômico 12000 DPI com iluminação RGB", "Periféricos", new BigDecimal("149.90"), 10, true, "/img/produtos/mouse.svg"),
                new Produto("Teclado Sem Estoque", "Teclado mecânico ABNT2 switch azul", "Periféricos", new BigDecimal("250.00"), 0, true, "/img/produtos/teclado.svg"),
                new Produto("Monitor Descontinuado", "Monitor LED 24 polegadas Full HD", "Monitores", new BigDecimal("900.00"), 3, false, "/img/produtos/monitor.svg"),

                // Notebooks
                new Produto("Ultrabook ProSlim 14", "Ultrabook fino em alumínio, Intel Core i5, 16GB RAM, SSD 512GB NVMe, Tela IPS Full HD", "Notebooks", new BigDecimal("3799.00"), 8, true, "/img/produtos/notebook.svg"),
                new Produto("Notebook Workstation Studio 16", "Workstation portátil, AMD Ryzen 7, 32GB RAM, SSD 1TB, Tela 16 polegadas QHD 165Hz", "Notebooks", new BigDecimal("6890.00"), 3, true, "/img/produtos/notebook.svg"),

                // Periféricos
                new Produto("Teclado Mecânico Wireless K87", "Teclado compacto TKL switch brown, conexão Bluetooth e USB-C com iluminação branca", "Periféricos", new BigDecimal("349.90"), 15, true, "/img/produtos/teclado.svg"),
                new Produto("Headset Gamer Surround 7.1", "Headset circumaural com drivers de 50mm e microfone removível com cancelamento de ruído", "Periféricos", new BigDecimal("289.90"), 12, true, "/img/produtos/headset.svg"),
                new Produto("Webcam Full HD 1080p Autofoco", "Webcam USB com lente de vidro, microfone duplo estéreo e tampa de privacidade", "Periféricos", new BigDecimal("219.00"), 9, true, "/img/produtos/webcam.svg"),

                // Monitores
                new Produto("Monitor Gamer Curvo 27\" 165Hz", "Painel VA 27 polegadas Full HD, 1ms MPRT, FreeSync Premium, DisplayPort e HDMI", "Monitores", new BigDecimal("1299.00"), 7, true, "/img/produtos/monitor.svg"),
                new Produto("Monitor Profissional 24\" IPS", "Monitor 23.8 polegadas Full HD IPS, 75Hz, ajuste de altura e rotação pivot", "Monitores", new BigDecimal("799.90"), 11, true, "/img/produtos/monitor.svg"),

                // Armazenamento
                new Produto("SSD NVMe M.2 1TB Gen4", "Unidade de estado sólido PCIe 4.0 x4 com leitura de até 5000 MB/s", "Armazenamento", new BigDecimal("479.90"), 20, true, "/img/produtos/ssd.svg"),
                new Produto("SSD SATA III 480GB", "SSD 2.5 polegadas para upgrade de notebooks e desktops, leitura de 540 MB/s", "Armazenamento", new BigDecimal("229.90"), 18, true, "/img/produtos/ssd.svg"),
                new Produto("HD Externo Portátil 2TB USB 3.2", "Disco rígido externo compacto plug-and-play para backup e transporte", "Armazenamento", new BigDecimal("429.00"), 14, true, "/img/produtos/ssd.svg"),

                // Hardware
                new Produto("Placa de Vídeo RTX 4060 8GB", "GPU GDDR6 Dual Fan com suporte a Ray Tracing e DLSS 3", "Hardware", new BigDecimal("2199.00"), 2, true, "/img/produtos/gpu.svg"),
                new Produto("Memória RAM DDR4 16GB (2x8GB)", "Kit dual-channel 3200MHz com dissipador de calor em alumínio", "Hardware", new BigDecimal("319.90"), 16, true, "/img/produtos/hardware.svg"),
                new Produto("Fonte Modular 650W 80 Plus Bronze", "Fonte ATX com PFC ativo, cabos flat e proteção contra surtos elétricos", "Hardware", new BigDecimal("389.90"), 10, true, "/img/produtos/hardware.svg")
        );

        int inseridos = 0;
        int atualizados = 0;
        List<Produto> existentes = produtoRepository.findAll();

        for (Produto item : catalogoInicial) {
            Optional<Produto> encontrado = existentes.stream()
                    .filter(p -> p.getNome().equalsIgnoreCase(item.getNome()))
                    .findFirst();

            if (encontrado.isEmpty()) {
                produtoRepository.save(item);
                inseridos++;
            } else if (encontrado.get().getImagemUrl() == null || encontrado.get().getImagemUrl().isBlank()) {
                Produto p = encontrado.get();
                p.setImagemUrl(item.getImagemUrl());
                produtoRepository.save(p);
                atualizados++;
            }
        }

        if (inseridos > 0 || atualizados > 0) {
            System.out.println("[DataSeeder] Catalogo sincronizado -> inseridos: " + inseridos + ", imagens atualizadas: " + atualizados);
        }
    }

    private void criarUsuarioSeNaoExistir(String nome, String email, String cpf, String senhaPura, PerfilUsuario perfil) {
        if (!usuarioRepository.existsByEmail(email)) {
            Usuario usuario = new Usuario(nome, email, cpf, passwordEncoder.encode(senhaPura), perfil);
            usuarioRepository.save(usuario);
            System.out.println("[DataSeeder] Usuario criado: " + email + " (" + perfil + ")");
        }
    }
}