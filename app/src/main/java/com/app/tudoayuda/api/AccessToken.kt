package com.app.tudoayuda.api

import com.google.firebase.auth.GoogleAuthCredential
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets

class AccessToken {

    private final val fireBaseMessagingScope: String? = null

    public fun getAccessToken(){
        try {

            val jsonString ="{\n" +
                    "  \"type\": \"service_account\",\n" +
                    "  \"project_id\": \"modular-bucksaw-421523\",\n" +
                    "  \"private_key_id\": \"5817ee950e183e5072593ece0c7919d43326fa6f\",\n" +
                    "  \"private_key\": \"-----BEGIN PRIVATE KEY-----\\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCV9cTXhm1zdQ/h\\nBFCYibklg9wNuaX3FGaAF0u0Urr8VNL/PxWqQFX8aHtYUEDv3mZ6lJYZxoviZueY\\ni9wxA2GXL1A/pteNpDO11MV2KaNn7SZ/+DCbzfpNQspoyzA+AWJMz/uVo12s5tpF\\nfVeF1gHYTfXim5tcIQi21A1OAI8z+Xen5cJPjaDhFvnVlOXeOMWayw2NcPz3T0/k\\nodsjU/2HDv01kZFkGp9EK9iVUi6r9Yqg0RhYFcejKv/51Fma0q2q8VICvEjJGWqK\\nso8fywBuKAyrQbA6kVYmWS4nyJYdnNM3SVovXj/T7zP0LdtYrho/5sOdTn8Eni24\\nTKeHwyzXAgMBAAECggEAGPm0zfx6kCcn/N7+GVmet2vNo4+O36bLJ3w5xI+eytXJ\\nym8USaWrbH1uRZggKJMO2E2U7jgOJifjXJm2k4cvosFjiSZdch6t6hPEy1hF+dIa\\nfme0mM5maKW+FlP49eq/F3HwQczSljBgnAAzKnwpFIBvek1WQ7LQw7pveNVJBGu/\\nl2fy2LaefEs2rOJqE2LFs9VeobUlUUpa7W5AwTfetO835/Qmh1rWNacwNTzq2gGf\\n3YdjAXX3MzJXTzLZt8YjZzR//1sNlwOfEw5oyIKq0en1iwRF9qK2klJrAR9RZDah\\nmnHpcvEHC9/7ZOFwMpY62mKYzDK9lLDxcp+FjIZWgQKBgQDTo29FiAmYrMlO/hK2\\n38Z/oT9tDjE79WKwSRHLarY1T0OHFa4hgBzNfCUFsUNRmU5wxufMEHWD4odNBq6m\\nytDOVmU9Y/0GSEDJZeZRch2K7TGQgS0/Ug+nwz+ug12HLeqwHbPttykVZ3eE3ROI\\n62+mfgfPAl9Hy1v3E4xZ8f6rQQKBgQC1ZKiIQZstK3finPEfKs0nxnwE5tOzcN6F\\nxDRIHew8w+kWZ6f+UI0iJYc8zIfiSAvWuO3b5FiY6PezAetk1j/bZ8geMVVLyhyG\\n0AAZ9b20cMjnO3aqrW8ByeAHW5AIf1nQVEDf6dS5KrOyQn8gEgt/9l+wo/ObVqha\\nKbxh2SFKFwKBgQCw4NYdgZ2rmTVCLLyNVKb8glKVHZhuaR6LAPa7ULtqAI4Kd0cq\\nPn1UC56RjF4b84oIXWTbOyJMEGZOLPiI89bhrHk+frO4rWhgKib9COfB9Y1IHX4o\\nfrgQ2PD/NFFVqj2L5bc8RKk0d13/kBlEhKiyuIBkNbJWOZLqA894WPUkQQKBgHRM\\nHwmNFpJ1Rh3ShX14EaSoyybRX3WyrdiRnPuHw8iJys2Ek96ngnUcHoLKl2xqyLxY\\nQJg05ODUrMrmNiemfbaL6XACLS+0W2nLveTm+0PO89/c7g4rt/orlijheY0ZKVo6\\nSoXFA4/cYu2tWJgVOa5HJb64vx0fCD0WeSM69O7tAoGAHb++wq1aaJtGjTsPgD0b\\nT3E0t/jCZjot7+J1UI9YncZI0NO2yvZRHiJtn+mHH4Ev1k/6cFuOjYHrlswQBO6v\\nAzXlRWjVfAmodIh4eo0ouYmg+SxlN74tfVeUv+40O4MA2R9ZCeKWTsnRv2Aia/Zy\\n0NXoISLquEYrExhK5s3oVRE=\\n-----END PRIVATE KEY-----\\n\",\n" +
                    "  \"client_email\": \"firebase-adminsdk-w7ii6@modular-bucksaw-421523.iam.gserviceaccount.com\",\n" +
                    "  \"client_id\": \"106750936316306931166\",\n" +
                    "  \"auth_uri\": \"https://accounts.google.com/o/oauth2/auth\",\n" +
                    "  \"token_uri\": \"https://oauth2.googleapis.com/token\",\n" +
                    "  \"auth_provider_x509_cert_url\": \"https://www.googleapis.com/oauth2/v1/certs\",\n" +
                    "  \"client_x509_cert_url\": \"https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk-w7ii6%40modular-bucksaw-421523.iam.gserviceaccount.com\",\n" +
                    "  \"universe_domain\": \"googleapis.com\"\n" +
                    "}"

            val stream = ByteArrayInputStream(jsonString.toByteArray(StandardCharsets.UTF_8))

//            val googleCredential= GoogeC.fromStram(stream).createScoped(Lists.new)

        }catch (e: Exception){

        }
    }
}