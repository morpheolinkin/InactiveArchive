package com.escola.inactivearchive.services;

import com.escola.inactivearchive.models.Aluno;
import com.escola.inactivearchive.repository.AlunoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlunoServiceTest {

    @Mock
    private AlunoRepository alunoRepository;

    @InjectMocks
    private AlunoService alunoService;

    @Test
    void listarTodos_respeitaOrdenacaoETamanhoValidos() {
        when(alunoRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        alunoService.listarTodos(null, 0, "nome", 20);

        var pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(alunoRepository).findAll(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("nome")).isNotNull();
    }

    @Test
    void listarTodos_tamanhoInvalidoVoltaParaDez() {
        when(alunoRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        alunoService.listarTodos(null, 0, "id", 999);

        var pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(alunoRepository).findAll(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);
    }

    @Test
    void listarParaExportacao_buscaPorNomeOuCpf() {
        Aluno aluno = new Aluno(1L, "ALUNO EXEMPLO", "000.000.000-00", LocalDate.of(2010, 1, 15));
        when(alunoRepository.buscarPorNomeOuCpfLista(eq("EXEMPLO"))).thenReturn(List.of(aluno));

        assertThat(alunoService.listarParaExportacao("EXEMPLO")).containsExactly(aluno);
    }

    @Test
    void obterEstatisticas_agregaTotaisERecentes() {
        when(alunoRepository.count()).thenReturn(42L);
        when(alunoRepository.contarAniversariantesDoMes(any(Integer.class))).thenReturn(3L);
        when(alunoRepository.obterMaiorId()).thenReturn(100L);
        when(alunoRepository.findTop5ByOrderByIdDesc()).thenReturn(List.of());

        var estatisticas = alunoService.obterEstatisticas();

        assertThat(estatisticas.totalAlunos()).isEqualTo(42L);
        assertThat(estatisticas.aniversariantesDoMes()).isEqualTo(3L);
        assertThat(estatisticas.proximoId()).isEqualTo(101L);
    }

    @Test
    void calcularIdade_retornaAnosCompletos() {
        Aluno aluno = new Aluno();
        aluno.setDataNascimento(LocalDate.now().minusYears(15).minusDays(1));

        assertThat(alunoService.calcularIdade(aluno)).isEqualTo(15);
    }
}
