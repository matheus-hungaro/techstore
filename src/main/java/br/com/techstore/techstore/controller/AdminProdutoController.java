package br.com.techstore.techstore.controller;

import br.com.techstore.techstore.dto.EstoqueRequest;
import br.com.techstore.techstore.dto.ProdutoRequest;
import br.com.techstore.techstore.dto.ProdutoResponse;
import br.com.techstore.techstore.dto.UploadImagemResponse;
import br.com.techstore.techstore.exception.BusinessException;
import br.com.techstore.techstore.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/produtos")
public class AdminProdutoController {

    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif", ".svg");
    private final ProdutoService produtoService;

    public AdminProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping
    public ResponseEntity<List<ProdutoResponse>> listarTodos(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Boolean ativo) {
        return ResponseEntity.ok(produtoService.listarAdmin(nome, categoria, ativo));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.buscarAdminPorId(id));
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> cadastrar(@Valid @RequestBody ProdutoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> editar(@PathVariable Long id, @Valid @RequestBody ProdutoRequest request) {
        return ResponseEntity.ok(produtoService.editar(id, request));
    }

    @PatchMapping("/{id}/estoque")
    public ResponseEntity<ProdutoResponse> atualizarEstoque(@PathVariable Long id, @Valid @RequestBody EstoqueRequest request) {
        return ResponseEntity.ok(produtoService.atualizarEstoque(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ProdutoResponse> inativar(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.inativar(id));
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<ProdutoResponse> reativar(@PathVariable Long id) {
        return ResponseEntity.ok(produtoService.reativar(id));
    }

    @PostMapping(value = "/upload-imagem", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadImagemResponse> uploadImagem(@RequestParam("arquivo") MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessException("Selecione um arquivo de imagem válido.");
        }

        String nomeOriginal = arquivo.getOriginalFilename() != null ? arquivo.getOriginalFilename().toLowerCase() : "";
        String extensao = nomeOriginal.contains(".") ? nomeOriginal.substring(nomeOriginal.lastIndexOf(".")) : ".png";
        if (!EXTENSOES_PERMITIDAS.contains(extensao)) {
            throw new BusinessException("Formato não suportado. Envie JPG, PNG, WEBP, GIF ou SVG.");
        }

        try {
            Path diretorio = Paths.get("uploads", "produtos").toAbsolutePath().normalize();
            Files.createDirectories(diretorio);

            String nomeArquivo = UUID.randomUUID() + extensao;
            Path destino = diretorio.resolve(nomeArquivo);
            Files.copy(arquivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

            return ResponseEntity.ok(new UploadImagemResponse(
                    "/uploads/produtos/" + nomeArquivo,
                    "Imagem enviada com sucesso!"
            ));
        } catch (IOException ex) {
            throw new BusinessException("Não foi possível salvar a imagem enviada.");
        }
    }
}