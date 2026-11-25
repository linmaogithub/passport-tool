package com.passport.lds.util;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.io.InputStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Date;

public class CertificateUtil {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    // 固定密钥资源路径
    private static final String FIXED_PRIVKEY_RESOURCE = "/keys/sod_private.der";
    private static final String FIXED_CERT_RESOURCE = "/keys/sod_cert.der";

    private static KeyAndCertificate fixedKeyAndCert = null;

    /**
     * 获取 SOD 签名密钥对（优先加载固定密钥，不存在则动态生成）
     */
    public static synchronized KeyAndCertificate getSelfSignedKeyAndCert() throws Exception {
        // 如果已经加载过，直接返回
        if (fixedKeyAndCert != null) {
            return fixedKeyAndCert;
        }

        // 尝试从资源加载固定密钥
        try {
            PrivateKey privateKey = loadPrivateKeyFromResource(FIXED_PRIVKEY_RESOURCE);
            X509Certificate certificate = loadCertificateFromResource(FIXED_CERT_RESOURCE);
            fixedKeyAndCert = new KeyAndCertificate(privateKey, certificate);
            System.out.println("[CertificateUtil] Loaded fixed SOD key from resources");
            return fixedKeyAndCert;
        } catch (Exception e) {
            System.out.println("[CertificateUtil] Fixed SOD key not found, generating new self-signed key...");
            KeyAndCertificate generated = generateSelfSigned();
            fixedKeyAndCert = generated;
            return generated;
        }
    }

    /**
     * 获取 SOD 签名密钥对：优先使用指定 keys 目录中的 sod_private.der / sod_cert.der，
     * 其次回退到 classpath 资源，最后动态生成。
     *
     * <p>这样 {@code keygen --sod} 写入项目 keys/ 的密钥才会真正被
     * {@code lds gen --sod} 使用（见代码审查 C-15）。</p>
     *
     * @param keysDir 项目 keys 目录；null 时退回旧的资源加载逻辑
     */
    public static synchronized KeyAndCertificate getSelfSignedKeyAndCert(Path keysDir) throws Exception {
        if (keysDir != null) {
            Path privPath = keysDir.resolve("sod_private.der");
            Path certPath = keysDir.resolve("sod_cert.der");
            if (Files.exists(privPath) && Files.exists(certPath)) {
                PrivateKey privateKey = loadPrivateKeyFromFile(privPath.toString());
                X509Certificate certificate = loadCertificateFromFile(certPath.toString());
                System.out.println("[CertificateUtil] Loaded SOD key from: " + keysDir);
                return new KeyAndCertificate(privateKey, certificate);
            }
            System.out.println("[CertificateUtil] No SOD key in " + keysDir + ", falling back to resources/generate");
        }
        return getSelfSignedKeyAndCert();
    }

    /**
     * 从资源加载私钥 (PKCS#8 DER 格式)
     */
    private static PrivateKey loadPrivateKeyFromResource(String resourcePath) throws Exception {
        try (InputStream in = CertificateUtil.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new Exception("Resource not found: " + resourcePath);
            }
            byte[] keyBytes = in.readAllBytes();
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            return kf.generatePrivate(spec);
        }
    }

    /**
     * 从资源加载 X.509 证书
     */
    private static X509Certificate loadCertificateFromResource(String resourcePath) throws Exception {
        try (InputStream in = CertificateUtil.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new Exception("Resource not found: " + resourcePath);
            }
            java.security.cert.CertificateFactory cf = java.security.cert.CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(in);
        }
    }

    /**
     * 从文件加载私钥（用于命令行导入）
     */
    public static PrivateKey loadPrivateKeyFromFile(String filePath) throws Exception {
        byte[] keyBytes = Files.readAllBytes(Paths.get(filePath));
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        return kf.generatePrivate(spec);
    }

    /**
     * 从文件加载证书（用于命令行导入）
     */
    public static X509Certificate loadCertificateFromFile(String filePath) throws Exception {
        try (InputStream in = Files.newInputStream(Paths.get(filePath))) {
            java.security.cert.CertificateFactory cf = java.security.cert.CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(in);
        }
    }

    /**
     * 导出当前使用的证书到文件
     */
    public static void exportCertificate(String outputPath) throws Exception {
        KeyAndCertificate keyCert = getSelfSignedKeyAndCert();
        byte[] encoded = keyCert.getCertificate().getEncoded();
        Path path = Paths.get(outputPath);
        Files.createDirectories(path.getParent());
        Files.write(path, encoded);
        System.out.println("Certificate exported to: " + outputPath);
    }

    /**
     * 导出当前使用的私钥到文件（谨慎使用！）
     */
    public static void exportPrivateKey(String outputPath) throws Exception {
        KeyAndCertificate keyCert = getSelfSignedKeyAndCert();
        byte[] encoded = keyCert.getPrivateKey().getEncoded();
        Path path = Paths.get(outputPath);
        Files.createDirectories(path.getParent());
        Files.write(path, encoded);
        System.out.println("Private key exported to: " + outputPath);
    }

    /**
     * 导出当前使用的公钥到文件
     */
    public static void exportPublicKey(String outputPath) throws Exception {
        KeyAndCertificate keyCert = getSelfSignedKeyAndCert();
        byte[] encoded = keyCert.getCertificate().getPublicKey().getEncoded();
        Path path = Paths.get(outputPath);
        Files.createDirectories(path.getParent());
        Files.write(path, encoded);
        System.out.println("Public key exported to: " + outputPath);
    }

    /**
     * 生成自签名证书（与真实护照 Subject 格式一致）
     */
    private static KeyAndCertificate generateSelfSigned() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA", "BC");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();

        Date startDate = new Date(System.currentTimeMillis() - 24L * 60 * 60 * 1000);
        Date endDate = new Date(System.currentTimeMillis() + 365L * 10 * 24 * 60 * 60 * 1000);

        // 测试证书 Subject：必须明确标识“仅测试”，不得冒用任何国家机构名称。
        // 真实护照使用各国 CVCA/DSC 证书链；本项目使用自签名证书，PA 预期不通过。
        X500Name issuerName = new X500Name(
            "CN=TEST ONLY - Passport Test CA 001, OU=Test Card, O=Not a real authority, C=XX"
        );
        BigInteger serial = BigInteger.valueOf(System.currentTimeMillis());

        X509v3CertificateBuilder certBuilder = new JcaX509v3CertificateBuilder(
            issuerName, serial, startDate, endDate, issuerName, keyPair.getPublic()
        );
        certBuilder.addExtension(Extension.basicConstraints, true, new BasicConstraints(true));
        certBuilder.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.digitalSignature | KeyUsage.keyCertSign));

        ContentSigner signer = new JcaContentSignerBuilder("SHA256WithRSA").build(keyPair.getPrivate());
        X509Certificate certificate = new JcaX509CertificateConverter().setProvider("BC").getCertificate(certBuilder.build(signer));

        System.out.println("[CertificateUtil] Generated new self-signed certificate");
        System.out.println("  Subject: " + certificate.getSubjectX500Principal());

        return new KeyAndCertificate(keyPair.getPrivate(), certificate);
    }

    /**
     * 生成固定密钥对并保存到文件（用于首次初始化）
     */
    public static KeyAndCertificate generateAndSaveFixedKey(String outputDir) throws Exception {

        // 如果没有指定输出目录，使用配置的 keys 路径
        if (outputDir == null || outputDir.trim().isEmpty()) {
            outputDir = com.passport.config.CardConfig.getInstance().getKeysPath().toString();
        }
        Path dir = Paths.get(outputDir);
        Files.createDirectories(dir);

        KeyAndCertificate keyCert = generateSelfSigned();

        Path privPath = dir.resolve("sod_private.der");
        Path certPath = dir.resolve("sod_cert.der");
        Path pubPath = dir.resolve("sod_public.der");

        Files.write(privPath, keyCert.getPrivateKey().getEncoded());
        Files.write(certPath, keyCert.getCertificate().getEncoded());
        Files.write(pubPath, keyCert.getCertificate().getPublicKey().getEncoded());

        System.out.println("Generated fixed SOD key pair:");
        System.out.println("  Private key: " + privPath);
        System.out.println("  Certificate: " + certPath);
        System.out.println("  Public key:  " + pubPath);

        return keyCert;
    }

    public static class KeyAndCertificate {
        private final PrivateKey privateKey;
        private final X509Certificate certificate;

        public KeyAndCertificate(PrivateKey pk, X509Certificate cert) {
            this.privateKey = pk;
            this.certificate = cert;
        }

        public PrivateKey getPrivateKey() { return privateKey; }
        public X509Certificate getCertificate() { return certificate; }
    }
}