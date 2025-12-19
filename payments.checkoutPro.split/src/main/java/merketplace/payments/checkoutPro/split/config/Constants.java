package merketplace.payments.checkoutPro.split.config;

import lombok.Data;

@Data
public class Constants {

    private String PUBLIC_KEY;
    private String ACCESS_TOKEN;
    private String CLIENT_ID;
    private String CLIENT_SECRET;
    private String URL_API;

    public Constants(){
        this.ACCESS_TOKEN = "";
        this.CLIENT_ID = "";
        this.PUBLIC_KEY = "";
        this.CLIENT_SECRET = "";
        this.URL_API = "https://d5b45ef94afc.ngrok-free.app";
    }


}
