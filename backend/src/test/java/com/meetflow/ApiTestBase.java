package com.meetflow;

import com.jayway.jsonpath.JsonPath;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Needs a PostgreSQL reachable with the DB_* variables; every test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestBase {

	@Autowired
	protected MockMvc mvc;

	/** @return the access token of the new account */
	protected String register(String name, String email) throws Exception {
		return read(mvc.perform(json(post("/api/auth/register"), """
				{"name": "%s", "email": "%s", "password": "correct-horse"}""".formatted(name, email))), "$.accessToken");
	}

	/** @param token null to send the request without a token */
	protected ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
		return mvc.perform((token != null) ? request.header("Authorization", "Bearer " + token) : request);
	}

	protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	protected static String read(ResultActions result, String path) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
	}

}
