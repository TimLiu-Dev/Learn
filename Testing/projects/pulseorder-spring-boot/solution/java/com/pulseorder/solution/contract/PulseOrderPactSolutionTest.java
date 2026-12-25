package com.pulseorder.solution.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import au.com.dius.pact.provider.spring.spring7.Spring7MockMvcTestTarget;
import com.pulseorder.orders.OrderErrors;
import com.pulseorder.orders.OrderService;
import com.pulseorder.orders.ProductEntity;
import com.pulseorder.orders.ProductRepository;
import com.pulseorder.web.CatalogController;
import com.pulseorder.web.OrderController;
import com.pulseorder.web.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** The worked example plus one more @State. The Android side of it is ModelOrderPactTest in pulsecart-android/solution. */
@Tag("pact")
@Provider("PulseOrder")
@PactFolder("../pulsecart-android/app/build/pacts")
@WebMvcTest({CatalogController.class, OrderController.class})
@Import(SecurityConfig.class)
class PulseOrderPactSolutionTest {

    @Autowired MockMvc http;
    @MockitoBean ProductRepository products;
    @MockitoBean OrderService orders;
    @MockitoBean JwtDecoder tokens;

    @BeforeEach
    void prepare(PactVerificationContext context) {
        context.setTarget(new Spring7MockMvcTestTarget(http));
        when(tokens.decode(any())).thenReturn(Jwt.withTokenValue("any").header("alg", "none").subject("ana").build());
    }

    @TestTemplate
    @ExtendWith(PactVerificationSpring7Provider.class)
    void theAnswerFitsTheContract(PactVerificationContext context) {
        context.verifyInteraction();
    }

    @State("the shop has products")
    void theShopHasProducts() {
        when(products.findAllByOrderByName()).thenReturn(List.of(new ProductEntity("COFFEE-1", "Coffee beans", 1_299, 5)));
    }

    @State("MUG-1 is sold out")
    void theMugIsSoldOut() {
        when(orders.place(any(), any(), any(), any())).thenThrow(new OrderErrors.OutOfStock("MUG-1"));
    }
}
