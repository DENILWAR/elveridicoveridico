package com.veridico.facturacion.infrastructure.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.veridico.facturacion.core.model.QrPayload;
import com.veridico.facturacion.core.ports.out.QrGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Adaptador para generación de códigos QR usando ZXing.
 *
 * Genera QR codes según especificaciones de la normativa de facturación.
 */
@Component
@Slf4j
public class QrGeneratorAdapter implements QrGenerator {

    @Value("${veridico.qr.size:300}")
    private int qrSize;

    @Value("${veridico.qr.enabled:true}")
    private boolean qrEnabled;

    @Override
    public byte[] generateQrImage(QrPayload payload) {
        if (!qrEnabled) {
            log.warn("QR generation is disabled");
            return new byte[0];
        }

        try {
            String qrContent = payload.toQrString();
            log.debug("Generating QR code for content: {} chars", qrContent.length());

            BitMatrix bitMatrix = createBitMatrix(qrContent);
            BufferedImage qrImage = MatrixToImageWriter.toBufferedImage(bitMatrix);

            return convertToByteArray(qrImage);

        } catch (WriterException e) {
            log.error("Error generating QR code", e);
            throw new RuntimeException("Failed to generate QR code", e);
        } catch (IOException e) {
            log.error("Error converting QR image to bytes", e);
            throw new RuntimeException("Failed to convert QR image", e);
        }
    }

    @Override
    public String generateQrBase64(QrPayload payload) {
        byte[] qrBytes = generateQrImage(payload);
        return java.util.Base64.getEncoder().encodeToString(qrBytes);
    }

    /**
     * Crea la matriz de bits del QR.
     */
    private BitMatrix createBitMatrix(String content) throws WriterException {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();

        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);

        return qrCodeWriter.encode(
                content,
                BarcodeFormat.QR_CODE,
                qrSize,
                qrSize,
                hints
        );
    }

    /**
     * Convierte la imagen a array de bytes PNG.
     */
    private byte[] convertToByteArray(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "PNG", baos);
        return baos.toByteArray();
    }
}
