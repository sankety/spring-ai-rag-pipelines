package io.github.sankety.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RagSimpleVectorStoreController.class)
class RagSimpleVectorStoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createReturnsOperationMessage() throws Exception {
        mockMvc.perform(post("/simple-app"))
                .andExpect(status().isOk())
                .andExpect(content().string("Create operation"));
    }

    @Test
    void readReturnsOperationMessage() throws Exception {
        mockMvc.perform(get("/simple-app"))
                .andExpect(status().isOk())
                .andExpect(content().string("Read operation"));
    }

    @Test
    void updateReturnsOperationMessage() throws Exception {
        mockMvc.perform(put("/simple-app"))
                .andExpect(status().isOk())
                .andExpect(content().string("Update operation"));
    }

    @Test
    void deleteReturnsOperationMessage() throws Exception {
        mockMvc.perform(delete("/simple-app"))
                .andExpect(status().isOk())
                .andExpect(content().string("Delete operation"));
    }
}