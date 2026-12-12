package br.edu.ifs.web1.coletaseletiva.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.edu.ifs.web1.coletaseletiva.exception.GlobalExceptionHandler;
import br.edu.ifs.web1.coletaseletiva.services.material.MaterialService;

@WebMvcTest(controllers = MaterialController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class MaterialPaginacaoControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    MaterialService materialService;

    @Test
    void padraoOrdenaPorNomeSemDiferenciarMaiusculasEDesempataPorId() throws Exception {
        when(materialService.listar(isNull(), any(Pageable.class))).thenReturn(Page.empty());

        mvc.perform(get("/api/v1/materiais")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(materialService).listar(isNull(), captor.capture());
        Pageable pagina = captor.getValue();
        assertThat(pagina.getPageNumber()).isZero();
        assertThat(pagina.getPageSize()).isEqualTo(20);
        assertThat(pagina.getSort().toList()).containsExactly(
                Sort.Order.asc("nome").ignoreCase(), Sort.Order.asc("id"));
    }

    @Test
    void aceitaOrdenacaoPermitidaComDesempateEPaginaSolicitada() throws Exception {
        when(materialService.listar(isNull(), any(Pageable.class))).thenReturn(Page.empty());

        mvc.perform(get("/api/v1/materiais").param("page", "2").param("size", "100")
                        .param("sort", "nome,desc"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(materialService).listar(isNull(), captor.capture());
        Pageable pagina = captor.getValue();
        assertThat(pagina.getPageNumber()).isEqualTo(2);
        assertThat(pagina.getPageSize()).isEqualTo(100);
        assertThat(pagina.getSort().toList()).containsExactly(Sort.Order.desc("nome"), Sort.Order.asc("id"));
    }

    @Test
    void rejeitaCampoDeOrdenacaoDesconhecido() throws Exception {
        mvc.perform(get("/api/v1/materiais").param("sort", "inexistente,asc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(materialService);
    }
}
