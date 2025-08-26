package com.assignment.pdf_serach;

import com.assignment.pdf_serach.service.PdfTextExtractor;
import com.assignment.pdf_serach.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PdfTextExtractor extractor;

    @MockBean
    private SearchService searchService;

    @Test
    void searchPdf_success() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.pdf",
                "application/pdf",
                "This is sample PDF content".getBytes()
        );

        MockMultipartFile query = new MockMultipartFile(
                "query",
                "",
                "text/plain",
                "sample".getBytes()
        );

        mockMvc.perform(multipart("/api/search/pdf")
                        .file(file)
                        .file(query)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.query").value("sample"));
    }


    @Test
    void searchPdf_missingFile_returnsBadRequest() throws Exception {
        MockMultipartFile queryPart = new MockMultipartFile(
                "query", "", "text/plain", "hello".getBytes()
        );

        mockMvc.perform(multipart("/api/search/pdf")
                        .file(queryPart)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());
    }
}
