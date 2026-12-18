package com.escola.inactivearchive.controllers;

import com.escola.inactivearchive.models.Aluno;
import com.escola.inactivearchive.services.AlunoService;
import com.escola.inactivearchive.services.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Controller Spring MVC responsável por gerenciar operações relacionadas a alunos.
 *
 * <p>Fornece endpoints para:
 * <ul>
 *   <li>Listar alunos com paginação e filtro por nome</li>
 *   <li>Exibir formulário de cadastro/edição</li>
 *   <li>Salvar e excluir alunos</li>
 *   <li>Gerar relatório em PDF</li>
 * </ul>
 * <p>
 * Mapeado em '/alunos'.
 * Depende de {@link com.escola.inactivearchive.services.AlunoService} e
 * {@link com.escola.inactivearchive.services.RelatorioService}.
 *
 * @since 1.0
 */
@Controller
@RequestMapping("/alunos")
public class AlunoController {

    private final AlunoService alunoService;
    private final RelatorioService relatorioService;

    /**
     * Construtor do controlador de alunos.
     *
     * @param alunoService     Serviço responsável por operações relacionadas a alunos.
     * @param relatorioService Serviço responsável por gerar relatórios.
     */
    public AlunoController(AlunoService alunoService, RelatorioService relatorioService) {
        this.alunoService = alunoService;
        this.relatorioService = relatorioService;
    }

    /**
     * Lista alunos com suporte a paginação e filtro por nome.
     *
     * @param nome  Nome do aluno para filtro (opcional).
     * @param page  Número da página a ser exibida (padrão: 0).
     * @param model Objeto para adicionar atributos à view.
     * @return Nome da view para exibir a lista de alunos.
     */
    @GetMapping
    public String listarAlunos(
            @RequestParam(value = "nome", required = false) String nome,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "ordenacao", defaultValue = "id") String ordenacao,
            @RequestParam(value = "tamanho", defaultValue = "10") int tamanho,
            Model model) {

        Page<Aluno> paginaAlunos = alunoService.listarTodos(nome, page, ordenacao, tamanho);
        model.addAttribute("alunos", paginaAlunos.getContent());
        model.addAttribute("paginaAtual", paginaAlunos.getNumber());
        model.addAttribute("totalPaginas", paginaAlunos.getTotalPages());
        model.addAttribute("totalItens", paginaAlunos.getTotalElements());
        model.addAttribute("termoBusca", nome);
        model.addAttribute("ordenacao", ordenacao);
        model.addAttribute("tamanho", tamanho);
        model.addAttribute("estatisticas", alunoService.obterEstatisticas());

        return "lista-alunos";
    }

    @GetMapping("/{id}")
    public String detalharAluno(@PathVariable Long id, Model model) {
        Aluno aluno = alunoService.buscarPorId(id);
        model.addAttribute("aluno", aluno);
        model.addAttribute("idade", alunoService.calcularIdade(aluno));
        return "detalhe-aluno";
    }

    /**
     * Exibe o formulário para cadastrar um novo aluno.
     *
     * @param model Objeto para adicionar atributos à view.
     * @return Nome da view para o formulário de cadastro.
     */
    @GetMapping("/novo")
    public String mostrarFormularioCadastro(Model model) {
        model.addAttribute("aluno", new Aluno());

        // Envia o próximo ID calculado para a caixinha azul no HTML
        model.addAttribute("proximoId", alunoService.obterProximoId());

        return "form-aluno";
    }

    /**
     * Exibe o formulário para editar um aluno existente.
     *
     * @param id    ID do aluno a ser editado.
     * @param model Objeto para adicionar atributos à view.
     * @return Nome da view para o formulário de edição.
     */
    @GetMapping("/editar/{id}")
    public String mostrarFormularioEdicao(@PathVariable Long id, Model model) {
        Aluno aluno = alunoService.buscarPorId(id);
        model.addAttribute("aluno", aluno);
        return "form-aluno";
    }

    /**
     * Salva um aluno (novo ou editado) no banco de dados.
     *
     * @param aluno  Objeto aluno a ser salvo.
     * @param result Resultado da validação do formulário.
     * @param model  Objeto para adicionar atributos à view.
     * @return Redireciona para a lista de alunos ou retorna ao formulário em caso de erro.
     */
    @PostMapping("/salvar")
    public String salvarAluno(@Valid @ModelAttribute("aluno") Aluno aluno, BindingResult result, Model model,
                              RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("mensagemErro", "Corrija os erros do formulário.");
            model.addAttribute("erros", result.getAllErrors());
            return "form-aluno";
        }

        boolean novo = aluno.getId() == null;
        alunoService.salvar(aluno);
        redirectAttributes.addFlashAttribute("mensagemSucesso",
                novo ? "Aluno arquivado com sucesso na pasta nº " + aluno.getId() + "."
                     : "Dados do aluno atualizados com sucesso.");
        return "redirect:/alunos";
    }

    /**
     * Exclui um aluno pelo ID.
     *
     * @param id ID do aluno a ser excluído.
     * @return Redireciona para a lista de alunos.
     */
    @PostMapping("/excluir/{id}")
    public String excluirAluno(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        alunoService.excluir(id);
        redirectAttributes.addFlashAttribute("mensagemSucesso",
                "Registro da pasta nº " + id + " excluído.");
        return "redirect:/alunos";
    }

    @GetMapping(value = "/exportar.csv", produces = "text/csv; charset=UTF-8")
    public void exportarCsv(@RequestParam(value = "nome", required = false) String nome,
                            HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=alunos-inativos.csv");
        var writer = response.getWriter();
        writer.write("\uFEFF"); // BOM para o Excel reconhecer UTF-8
        writer.println("Nº Pasta;Nome Completo;CPF;Data de Nascimento");
        var formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Aluno aluno : alunoService.listarParaExportacao(nome)) {
            writer.printf("%d;%s;%s;%s%n",
                    aluno.getId(),
                    escaparCsv(aluno.getNome()),
                    escaparCsv(aluno.getCpf()),
                    aluno.getDataNascimento() == null ? "" : aluno.getDataNascimento().format(formatter));
        }
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        String limpo = valor.replace("\"", "\"\"");
        return limpo.contains(";") || limpo.contains("\"") ? "\"" + limpo + "\"" : limpo;
    }

    /**
     * Gera um relatório em PDF contendo os dados dos alunos.
     *
     * @param response Objeto HttpServletResponse para configurar o cabeçalho e o conteúdo do PDF.
     * @throws IOException Se ocorrer um erro ao escrever o PDF na resposta.
     */
    @GetMapping("/relatorio")
    public void gerarRelatorioPdf(HttpServletResponse response) throws IOException {
        response.setContentType("application/pdf");

        DateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd_HH:mm:ss");
        String currentDateTime = dateFormatter.format(new Date());

        String headerKey = "Content-Disposition";
        String headerValue = "attachment; filename=alunos_" + currentDateTime + ".pdf";
        response.setHeader(headerKey, headerValue);

        relatorioService.exportarPdf(response);
    }
}