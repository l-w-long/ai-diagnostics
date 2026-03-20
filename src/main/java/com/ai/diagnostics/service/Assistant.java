package com.ai.diagnostics.service;

import com.ai.diagnostics.service.DiagnosticsTools;
import dev.langchain4j.service.AiServices;

public interface Assistant {

    String diagnose(String errorLog);
}
