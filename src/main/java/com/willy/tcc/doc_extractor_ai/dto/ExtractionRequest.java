package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.util.List;

// DTO que representa o corpo da requisição que virá do frontend
/* Ex.:
*  {
*   "models": ["GPT", "GEMINI"],
*   "approaches": ["OCR_TEXT", "OCR_WITH_COORDINATES"]
*  }
*
*
*
* */
public record ExtractionRequest(
        List<LlmModel> models,
        List<ExtractionApproach> approaches
) {
}