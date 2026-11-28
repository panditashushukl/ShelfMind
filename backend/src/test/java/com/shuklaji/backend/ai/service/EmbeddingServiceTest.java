package com.shuklaji.backend.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class EmbeddingServiceTest {

    private EmbeddingModel mockEmbeddingModel;
    private EmbeddingService service;

    @BeforeEach
    void start() {
        mockEmbeddingModel = mock(EmbeddingModel.class);
        when(mockEmbeddingModel.embed(anyString())).thenReturn(new float[]{0.1f, 0.2f, 0.3f});
        service = new EmbeddingService(mockEmbeddingModel);
    }

    @Test
    void embedQuery_embedsTheLowercasedNormalisedText() {
        assertThat(service.embedQuery("  Effective   JAVA ")).containsExactly(0.10000000149011612, 0.20000000298023224, 0.30000001192092896);
        verify(mockEmbeddingModel).embed("effective java");
    }

    @Test
    void embedQuery_sameQuestionInAnyCasing_isOneCall() {
        service.embedQuery("Effective Java");
        service.embedQuery("effective java");
        service.embedQuery("EFFECTIVE  JAVA");
        verify(mockEmbeddingModel, times(1)).embed("effective java");
    }

    @Test
    void embed_handlesNullOrEmptyGracefully() {
        when(mockEmbeddingModel.embed("empty")).thenReturn(new float[0]);
        assertThat(service.embed("empty")).isNull();
    }
}
