package com.willy.tcc.doc_extractor_ai.dto;

import java.util.List;
import java.util.UUID;

// DTO que representa a resposta completa de uma execução
/* Ex.:
*  Se usuario escolher:
*  {
*   "models": ["GPT", "GEMINI"],
*   "approaches": ["OCR_TEXT", "RAW_DOCUMENT"]
*  }
*
*  O backend vai executar 4 combinações e retornar:
*  {
*   "documentId": "...",
*   "totalExecutions": 4,
*   "results": [...]
*  }
*
* */
public record ExtractionExecutionResponse(
        UUID documentId,
        int totalExecutions,
        List<ExtractionResultResponse> results
) {
}