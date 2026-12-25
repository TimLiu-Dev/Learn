package com.pulseorder.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import au.com.dius.pact.provider.spring.spring7.Spring7MockMvcTestTarget;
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

/**
 * WORKED EXAMPLE: the provider side of a contract (lesson 0014). Pact reads the file that the Android app wrote, sends
 * each request in it to the real controllers, and compares the answers. Run it with ./gradlew pactTest.
 */
@Tag("pact") // not part of ./gradlew test, because it needs the file from the other project
@Provider("PulseOrder")
@PactFolder("../pulsecart-android/app/build/pacts")
@WebMvcTest({CatalogController.class, OrderController.class})
@Import(SecurityConfig.class)
class PulseOrderPactTest {

    @Autowired MockMvc http;
    @MockitoBean ProductRepository products;
    @MockitoBean OrderService orders; // for your second request
    @MockitoBean JwtDecoder tokens;

    @BeforeEach
    void prepare(PactVerificationContext context) {
        context.setTarget(new Spring7MockMvcTestTarget(http));
        // The contract contains an example token. Here every token belongs to ana: token checks have their own tests.
        when(tokens.decode(any())).thenReturn(Jwt.withTokenValue("any").header("alg", "none").subject("ana").build());
    }

    @TestTemplate // runs once for each request in the contract
    @ExtendWith(PactVerificationSpring7Provider.class)
    void theAnswerFitsTheContract(PactVerificationContext context) {
        context.verifyInteraction();
    }

    /** The same sentence as in given(...) on the Android side. Prepares the data for the request. */
    @State("the shop has products")
    void theShopHasProducts() {
        // Other values than in the contract, on purpose: only the names and types of the fields have to fit.
        when(products.findAllByOrderByName()).thenReturn(List.of(new ProductEntity("COFFEE-1", "Coffee beans", 1_299, 5)));
    }

    // TODO: one more @State method for your second request
}
