package com.escola.inactivearchive.config;

import com.escola.inactivearchive.repository.AlunoRepository;
import com.escola.inactivearchive.util.GeradorCpf;
import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.sql.Connection;
import javax.sql.DataSource;

@Configuration
public class CargaDados {

    private static final Logger logger = LoggerFactory.getLogger(CargaDados.class);

    private final String arquivoCargaInicial;

    public CargaDados(@Value("${app.carga-inicial.arquivo:}") String arquivoCargaInicial) {
        this.arquivoCargaInicial = arquivoCargaInicial;
    }

    private byte[] lerArquivoCargaInicial() throws Exception {
        if (arquivoCargaInicial.startsWith("classpath:")) {
            String recurso = arquivoCargaInicial.substring("classpath:".length());
            try (InputStream in = new ClassPathResource(recurso).getInputStream()) {
                return in.readAllBytes();
            }
        }
        return Files.readAllBytes(Path.of(arquivoCargaInicial));
    }

    @Bean
    CommandLineRunner iniciarBancoDeDados(AlunoRepository alunoRepository, JdbcTemplate jdbcTemplate) {
        return args -> {
            if (arquivoCargaInicial == null || arquivoCargaInicial.isBlank()) {
                logger.info("Carga inicial desativada: CARGA_INICIAL_ARQUIVO não definido.");
                return;
            }

            logger.info("Verificando importação da carga inicial...");

            if (alunoRepository.count() == 0) {
                logger.info("Banco vazio. Preparando leitura do arquivo de carga inicial...");

                try {
                    // 1. Detectar separador
                    byte[] conteudoCsv = lerArquivoCargaInicial();
                    char separador = ',';
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(
                            new ByteArrayInputStream(conteudoCsv), StandardCharsets.UTF_8))) {
                        String primeiraLinha = br.readLine();
                        if (primeiraLinha != null && primeiraLinha.contains(";")) {
                            separador = ';';
                        }
                    }

                    // 2. Configurar parser
                    CSVParser parser = new CSVParserBuilder().withSeparator(separador).build();
                    InputStreamReader reader = new InputStreamReader(
                            new ByteArrayInputStream(conteudoCsv), StandardCharsets.UTF_8);

                    try (CSVReader csvReader = new CSVReaderBuilder(reader).withCSVParser(parser).build()) {

                        String[] linha;
                        int importados = 0;
                        int ignorados = 0;
                        int linhaAtual = 0;

                        // Prepara o SQL de inserção direta (MUITO mais rápido e seguro para IDs fixos)
                        String sqlInsert = "INSERT INTO alunos (id, nome, cpf, data_nascimento) VALUES (?, ?, ?, ?)";

                        while ((linha = csvReader.readNext()) != null) {
                            linhaAtual++;

                            // Correção do erro da Linha 1: Ignora se for "N", "Nº", etc.
                            if (linha.length < 3 || linha[0].trim().startsWith("N") || linha[0].trim().isEmpty()) {
                                ignorados++;
                                continue;
                            }

                            try {
                                // Ler dados
                                Long idExcel = Long.parseLong(linha[0].trim());
                                String nome = linha[1].trim().toUpperCase();
                                String cpf = GeradorCpf.gerarCPF(); // Gera CPF fake válido

                                LocalDate dataNasc;
                                String dataStr = linha[2].trim();

                                // Tenta converter Data
                                try {
                                    // Tenta formato do Excel/CSV (geralmente vem como yyyy-MM-dd ou dd/MM/yyyy)
                                    if (dataStr.contains("/")) {
                                        dataNasc = LocalDate.parse(dataStr, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                                    } else {
                                        dataNasc = LocalDate.parse(dataStr);
                                    }
                                } catch (Exception e) {
                                    // Se falhar, define data padrão nula ou fixa para não perder o registro
                                    // System.out.println("Aviso: Data inválida na linha " + linhaAtual + ". Usando data padrão.");
                                    dataNasc = LocalDate.of(2000, 1, 1);
                                }

                                // EXECUTA O INSERT DIRETO (Pula o Hibernate)
                                jdbcTemplate.update(sqlInsert, idExcel, nome, cpf, dataNasc);

                                importados++;

                            } catch (Exception e) {
                                logger.error("ERRO CRÍTICO na linha {}: {}", linhaAtual, e.getMessage());
                                ignorados++;
                            }
                        }

                        logger.info("Carga inicial concluída: {} importados, {} ignorados.", importados, ignorados);

                        // Ajusta sequência de acordo com o banco ativo (Postgres x H2)
                        DataSource ds = jdbcTemplate.getDataSource();
                        if (ds == null) {
                            logger.warn("DataSource é null - não é possível ajustar sequência automaticamente.");
                        } else {
                            try (Connection conn = ds.getConnection()) {
                                String dbName = conn.getMetaData().getDatabaseProductName().toLowerCase();
                                if (dbName.contains("postgres")) {
                                    // Postgres: usa setval para a sequência
                                    jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('public.alunos', 'id'), COALESCE((SELECT MAX(id) FROM public.alunos) + 1, 1), false)");
                                } else if (dbName.contains("h2")) {
                                    // H2: reinicia a identity da coluna
                                    Long max = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM alunos", Long.class);
                                    long next = (max == null ? 1L : max + 1L);
                                    jdbcTemplate.execute("ALTER TABLE alunos ALTER COLUMN id RESTART WITH " + next);
                                } else {
                                    logger.warn("Banco não suportado para ajuste automático de sequência: {} - pulando.", dbName);
                                }
                                logger.info("Sequência do banco ajustada.");
                            } catch (Exception e) {
                                logger.error(">>> Erro ajustando sequência: {}", e.getMessage(), e);
                            }
                        }

                    }

                } catch (Exception e) {
                    logger.error(">>> ERRO GERAL: {}", e.getMessage(), e);
                }
            } else {
                logger.info("O banco já tem dados. Carga inicial ignorada.");
            }
        };
    }
}
