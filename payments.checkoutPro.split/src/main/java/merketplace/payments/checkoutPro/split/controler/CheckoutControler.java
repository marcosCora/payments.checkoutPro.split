package merketplace.payments.checkoutPro.split.controler;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import merketplace.payments.checkoutPro.split.entity.DataPayment;
import merketplace.payments.checkoutPro.split.service.CheckoutService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class CheckoutControler {

    private final CheckoutService checkoutService;

    /// Recibe el id del usuario al que se le asignara el token asociado al intermediario
    @GetMapping("/authorize/{id}")
    public ResponseEntity<?> authorize(@PathVariable Long id) throws Exception{
        return this.checkoutService.authorize(id);
    }

    /// Este endpoint es consumido por Mercado Pago
    @GetMapping("/connect-OAuth")
    public void OAuthhCallback(@RequestParam String code, @RequestParam Long state, HttpServletResponse response) throws Exception{
        this.checkoutService.connect(code, state);
        response.sendRedirect("https://github.com/marcosCora");
    }

    @GetMapping("/preference")
    public ResponseEntity<?> createPreference(@RequestBody DataPayment dataPayment){
        return this.checkoutService.createPreference(dataPayment);
    }

    @PostMapping("/notification")
    public void notificationMercadoPago(@RequestBody Map<String, Object> payload){
        System.out.println("Notification: " + payload);
    }


}
