package br.com.meuconcurso.questoes.infrastructure.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ollama", url = "${app.clients.ollama.url}")
public interface OllamaClient {

    @PostMapping("/api/generate")
    GerarResponse gerar(@RequestBody GerarRequest request);

    record GerarRequest(String model, String prompt, boolean stream, boolean think, Opcoes options) {
    }

    record Opcoes(@JsonProperty("num_predict") int numPredict) {
    }

    record GerarResponse(String model, String response, boolean done) {
    }
}
