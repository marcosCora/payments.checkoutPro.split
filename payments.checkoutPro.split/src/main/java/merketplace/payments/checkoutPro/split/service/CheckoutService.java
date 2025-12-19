package merketplace.payments.checkoutPro.split.service;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.common.IdentificationRequest;
import com.mercadopago.client.oauth.OauthClient;
import com.mercadopago.client.preference.*;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.oauth.CreateOauthCredential;
import com.mercadopago.resources.preference.Preference;
import lombok.RequiredArgsConstructor;
import merketplace.payments.checkoutPro.split.config.Constants;
import merketplace.payments.checkoutPro.split.entity.DataPayment;
import merketplace.payments.checkoutPro.split.entity.User;
import merketplace.payments.checkoutPro.split.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private static Constants constants = new Constants();
    private final UserRepository userRepository;

    /// Lo que hace este metodo es basicamente generar la URL con algunos datos necesarios para que
    /// Mercado Pago pueda generar la autorizacion de tu cuenta osociada a la cuenta de la persona
    /// que se lleva una comision
    public ResponseEntity<?> authorize(Long idUser) throws Exception {
        Map<String, String> response = new HashMap<>();
        if (this.userRepository.findById(idUser).isPresent()) {
            /// URL que consumira Mercado Pago al momento de generar la autorizacion
            String redirectUrl = constants.getURL_API() + "/payments/connect-OAuth";
            String url = UriComponentsBuilder.fromUriString("https://auth.mercadopago.com/authorization")
                    .queryParam("client_id", constants.getCLIENT_ID())
                    .queryParam("response_type", "code")
                    .queryParam("platform_id", "mp")
                    .queryParam("state", idUser)
                    .queryParam("redirect_uri", redirectUrl)
                    .build()
                    .toUriString();
            response.put("url", url);
            response.put("status-code", HttpStatus.OK.toString());
            return ResponseEntity.status(HttpStatus.OK).body(response);
        }
        return ResponseEntity.badRequest().build();
    }

    /// Este metodo es el que Mercado Pago consume al momento de realizar la conexion OAuth
    /// Se solicita el token para que recibe el pago pero con la diferencia de que este token esta asociado a una cuenta
    /// de la cual recibira la comision que se indique al crear la preferencia de pago.
    public void connect(String code, Long idUser) throws Exception {
        try {
            System.out.println("Code: " + code + " Id User: " + idUser);
            MPRequestOptions mpRequestOptions = MPRequestOptions.builder().accessToken(constants.getACCESS_TOKEN()).build();

            OauthClient oauthClient = new OauthClient();
            CreateOauthCredential credentials = oauthClient.createCredential(code,
                    constants.getURL_API() + "/payments/connect-OAuth", mpRequestOptions);

            Optional<User> user = this.userRepository.findById(idUser);
            user.get().setAccessToken(credentials.getAccessToken());
            System.out.println("User: " + user.get());
            this.userRepository.save(user.get());
        } catch (MPApiException e) {
            System.out.println("STATUS: " + e.getStatusCode());
            System.out.println("RESPONSE: " + e.getMessage());
        }
    }

    public ResponseEntity<?> createPreference(DataPayment dataPayment){
        HashMap<String, String> response = new HashMap<>();
        try{
            /// Primero hago una pqueña verifiacion para chequear que el usuario que tiene que recibir la plata exista
            /// Como tambien que este mismo contenga su token ya que sin el el pago no se puede generar
            Optional<User> userOptional = this.userRepository.findById(dataPayment.getIdUser());
            if(userOptional.isEmpty()){
                response.put("status", HttpStatus.NOT_FOUND.toString());
                response.put("message", "User Not Found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            if(userOptional.get().getAccessToken().isEmpty()){
                response.put("status", HttpStatus.CONFLICT.toString());
                response.put("message", "The user does not have a valid OAuth authorization to receive payments.");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            }

            User user = userOptional.get();
            MercadoPagoConfig.setAccessToken(user.getAccessToken());

            /// Aqui se crea ese objeto X por el cual se esta pagando, luego es almacenado en una lista ya que pueden
            /// ser varios objetos por los cuales se esta pagando.
            PreferenceItemRequest itemRequest = PreferenceItemRequest.builder()
                    .title("Example")
                    .description("Description")
                    .quantity(1)
                    .currencyId("ARS")
                    .unitPrice(dataPayment.getAmount())
                    .build();
            List<PreferenceItemRequest> items = new ArrayList<>();
            items.add(itemRequest);

            /// Aqui se colocan las URL a donde se va a rediriguir mercado pago una vez se intente realizar el pago
            PreferenceBackUrlsRequest backUrlsRequest = PreferenceBackUrlsRequest.builder()
                    .success("https://www.linkedin.com/in/marcoscorasaniti/")
                    .pending("https://www.linkedin.com/in/marcoscorasaniti/")
                    .failure("https://www.linkedin.com/in/marcoscorasaniti/")
                    .build();

            /// Datos del pagador
            PreferencePayerRequest payer = PreferencePayerRequest.builder()
                    .name(user.getName())
                    .email(user.getEmail())
                    .identification(
                            IdentificationRequest.builder()
                                    .type("id")
                                    .number(user.getId().toString())
                                    .build()
                    )
                    .build();
            PreferencePaymentMethodsRequest preferencePaymentMethodsRequest = PreferencePaymentMethodsRequest
                    .builder()
                    .installments(2)//cuotas max
                    .defaultInstallments(1)
                    .excludedPaymentMethods(List.of())
                    .excludedPaymentTypes(List.of())
                    .build();

            PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                    .items(items)
                    .payer(payer)
                    .backUrls(backUrlsRequest)
                    .autoReturn("approved")
                    .notificationUrl("https://d5b45ef94afc.ngrok-free.app/payments/notification")
                    .paymentMethods(preferencePaymentMethodsRequest)
                    .marketplace("8625459553770844")
                    .marketplaceFee(dataPayment.getCommission())
                    .dateOfExpiration(OffsetDateTime.now().plusHours(1)) /// Defenimos el tiempo que esta preferencia permanecera activa
                    .statementDescriptor("Preferencia")
                    .build();
            PreferenceClient preferenceClient = new PreferenceClient();
            Preference preference = preferenceClient.create(preferenceRequest);

            response.put("Status: ", HttpStatus.OK.toString());
            response.put("Link_payment", preference.getInitPoint());
            return ResponseEntity.status(HttpStatus.OK).body(response);

        }catch (IllegalArgumentException ex){
            response.put("Status: ", HttpStatus.BAD_REQUEST.toString());
            response.put("Error", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }catch (MPException | MPApiException ex){
            response.put("Status: ", HttpStatus.INTERNAL_SERVER_ERROR.toString());
            response.put("Error", "Error Mercado Pago: " + ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

}
