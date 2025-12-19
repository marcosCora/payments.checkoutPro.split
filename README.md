# Mercado Pago OAuth + Split Payments (Spring Boot)

Este proyecto demuestra una implementación real y funcional de OAuth con Mercado Pago para habilitar pagos con split (marketplace + comisión) utilizando Spring Boot.

Tecnologías utilizadas

- Java 17
- Spring Boot
- Mercado Pago Java SDK
- OAuth 2.0

## Conceptos clave del proyecto
Roles involucrados
Este flujo contempla tres actores:

1. Comprador
    Quien realiza el pago.
2. Vendedor
    Usuario que recibe el dinero del pago.
3. Marketplace / Comisionista
    Plataforma que cobra una comisión por la transacción.

Mercado Pago permite este esquema mediante:

- OAuth para vincular cuentas
- marketplace_fee para definir la comisión

## Flujo general de la aplicación

1. El vendedor autoriza su cuenta de Mercado Pago vía OAuth.
2. Mercado Pago devuelve un access_token asociado al vendedor.
3. El token se guarda en la base de datos.
4. Se genera una preferencia de pago usando ese token.
5. Se aplica una comisión mediante marketplace_fee.
6. El comprador realiza el pago.
7. Mercado Pago notifica el resultado mediante webhooks.

## Endpoints expuestos

1. Autorizar cuenta del vendedor
  GET /payments/authorize/{id}

    Descripción
    Genera la URL de autorización OAuth que el vendedor debe abrir para conectar su      cuenta de Mercado Pago.
    
    Qué hace internamente
    
    - Verifica que el usuario exista
    - Construye la URL de autorización con:
      - client_id
      - redirect_uri
      - state (id del usuario)

2. Callback OAuth (Mercado Pago)
    GET /payments/connect-OAuth

    Descripción
    Endpoint consumido directamente por Mercado Pago luego de la autorización.
   
    Qué hace
    
      - Recibe el code OAuth
      - Solicita el access_token
      - Asocia el token al usuario correspondiente
      - Persiste el token en base de datos
    
    Este token es imprescindible para generar pagos en nombre del vendedor.

4. Crear preferencia de pago
    GET /payments/preference
    
    
    Body
    
    <img width="280" height="142" alt="image" src="https://github.com/user-attachments/assets/d8f8c0b9-a6c1-4278-9519-b2f277f83b2e" />

    
    Descripción
    Crea una preferencia de pago usando el access_token del vendedor.
    
    Validaciones
    
    - El usuario existe
    - El usuario tiene OAuth autorizado
    - El token es válido
   
   Características
    - Pago en ARS
    - Máximo 2 cuotas
    - URLs de retorno configuradas
    - Expiración de la preferencia
    - Comisión aplicada vía marketplace_fee

4. Webhook de notificaciones
  POST /payments/notification
  
  Descripción
  Recibe notificaciones de Mercado Pago sobre el estado del pago.
  
  Actualmente el endpoint solo imprime el payload.
  En una implementación productiva debería:
  
  - Validar la notificación
  - Consultar el estado del pago
  - Actualizar el estado en la base de datos

Modelo de datos relevante

DataPayment

<img width="462" height="162" alt="image" src="https://github.com/user-attachments/assets/1925bc88-c16d-4d8e-ace0-cee0c8ff2608" />


Define:

- Usuario que recibe el pago
- Monto total
- Comisión del marketplace

Consideraciones importantes

Nunca usar el access token del marketplace para crear la preferencia
Debe usarse el token del vendedor obtenido por OAuth.

El state en OAuth se usa para identificar al usuario de forma segura.

El uso de Ngrok es solo para pruebas locales.

Las URLs y tokens deben manejarse mediante variables de entorno.
