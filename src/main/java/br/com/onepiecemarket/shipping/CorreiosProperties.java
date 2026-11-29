package br.com.onepiecemarket.shipping;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "marketplace.shipping.correios")
public class CorreiosProperties {

    private String environment = "homologation";
    private String username;
    private String accessCode;
    private String postingCardNumber;
    private String contractNumber;
    private Integer regionalOffice;
    private String serviceCode;
    private Integer itemWeightGrams;
    private Integer packageWeightGrams;
    private Integer packageLengthCm;
    private Integer packageWidthCm;
    private Integer packageHeightCm;
    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(10);

    public String apiBaseUrl() {
        return "production".equalsIgnoreCase(environment)
                ? "https://api.correios.com.br"
                : "https://apihom.correios.com.br";
    }

    public boolean isConfigured() {
        return ("production".equalsIgnoreCase(environment) || "homologation".equalsIgnoreCase(environment))
                && hasText(username)
                && hasText(accessCode)
                && hasText(postingCardNumber)
                && hasText(serviceCode)
                && itemWeightGrams != null && itemWeightGrams > 0
                && packageWeightGrams != null && packageWeightGrams > 0
                && packageLengthCm != null && packageLengthCm > 0
                && packageWidthCm != null && packageWidthCm > 0
                && packageHeightCm != null && packageHeightCm > 0
                && (contractNumber == null || contractNumber.isBlank() || regionalOffice != null);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAccessCode() { return accessCode; }
    public void setAccessCode(String accessCode) { this.accessCode = accessCode; }
    public String getPostingCardNumber() { return postingCardNumber; }
    public void setPostingCardNumber(String postingCardNumber) { this.postingCardNumber = postingCardNumber; }
    public String getContractNumber() { return contractNumber; }
    public void setContractNumber(String contractNumber) { this.contractNumber = contractNumber; }
    public Integer getRegionalOffice() { return regionalOffice; }
    public void setRegionalOffice(Integer regionalOffice) { this.regionalOffice = regionalOffice; }
    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String serviceCode) { this.serviceCode = serviceCode; }
    public Integer getItemWeightGrams() { return itemWeightGrams; }
    public void setItemWeightGrams(Integer itemWeightGrams) { this.itemWeightGrams = itemWeightGrams; }
    public Integer getPackageWeightGrams() { return packageWeightGrams; }
    public void setPackageWeightGrams(Integer packageWeightGrams) { this.packageWeightGrams = packageWeightGrams; }
    public Integer getPackageLengthCm() { return packageLengthCm; }
    public void setPackageLengthCm(Integer packageLengthCm) { this.packageLengthCm = packageLengthCm; }
    public Integer getPackageWidthCm() { return packageWidthCm; }
    public void setPackageWidthCm(Integer packageWidthCm) { this.packageWidthCm = packageWidthCm; }
    public Integer getPackageHeightCm() { return packageHeightCm; }
    public void setPackageHeightCm(Integer packageHeightCm) { this.packageHeightCm = packageHeightCm; }
    public Duration getConnectTimeout() { return connectTimeout; }
    public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }
    public Duration getReadTimeout() { return readTimeout; }
    public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }
}
