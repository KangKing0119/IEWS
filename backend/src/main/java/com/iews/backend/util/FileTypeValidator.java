package com.iews.backend.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

/**
 * 文件类型验证工具类
 * 通过Magic Number验证文件真实类型，防止Content-Type伪造
 */
public class FileTypeValidator {
    
    // 图片文件的Magic Number
    private static final List<FileSignature> IMAGE_SIGNATURES = Arrays.asList(
        // JPEG
        new FileSignature(new byte[]{(byte)0xFF, (byte)0xD8, (byte)0xFF}, "image/jpeg", ".jpg", ".jpeg"),
        // PNG
        new FileSignature(new byte[]{(byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}, "image/png", ".png"),
        // GIF
        new FileSignature(new byte[]{(byte)0x47, 0x49, 0x46, 0x38}, "image/gif", ".gif"),
        // GIF89a
        new FileSignature(new byte[]{(byte)0x47, 0x49, 0x46, 0x38, 0x39, 0x61}, "image/gif", ".gif"),
        // WEBP (RIFF...WEBP)，第三个参数为 checkOffset（8），后续为扩展名
        new FileSignature(new byte[]{(byte)0x52, 0x49, 0x46, 0x46}, "image/webp", 8, ".webp") // 需要检查第8-11字节是否为WEBP
    );
    
    /**
     * 验证文件是否为有效的图片
     * @param file 上传的文件
     * @return true表示是有效的图片文件
     */
    public static boolean isValidImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }
        
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = new byte[12];
            int bytesRead = inputStream.read(header);
            
            if (bytesRead < 3) {
                return false;
            }
            
            // 检查所有图片签名
            for (FileSignature signature : IMAGE_SIGNATURES) {
                if (matchesSignature(header, bytesRead, signature)) {
                    // 对于WEBP，需要额外检查
                    if (signature.mimeType.equals("image/webp")) {
                        return checkWebpSignature(header, bytesRead);
                    }
                    return true;
                }
            }
            
            return false;
        } catch (IOException e) {
            return false;
        }
    }
    
    /**
     * 检查文件签名是否匹配
     */
    private static boolean matchesSignature(byte[] header, int bytesRead, FileSignature signature) {
        int checkLength = signature.checkOffset > 0 ? signature.checkOffset : signature.signature.length;
        
        if (bytesRead < checkLength) {
            return false;
        }
        
        for (int i = 0; i < signature.signature.length; i++) {
            if (header[i] != signature.signature[i]) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * 检查WEBP文件签名（RIFF...WEBP）
     */
    private static boolean checkWebpSignature(byte[] header, int bytesRead) {
        if (bytesRead < 12) {
            return false;
        }
        
        // 检查第8-11字节是否为 "WEBP"
        return header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
    }
    
    /**
     * 获取文件的真实MIME类型
     * @param file 上传的文件
     * @return MIME类型，如果无法识别返回null
     */
    public static String getRealMimeType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = new byte[12];
            int bytesRead = inputStream.read(header);
            
            if (bytesRead < 3) {
                return null;
            }
            
            for (FileSignature signature : IMAGE_SIGNATURES) {
                if (matchesSignature(header, bytesRead, signature)) {
                    if (signature.mimeType.equals("image/webp")) {
                        if (checkWebpSignature(header, bytesRead)) {
                            return signature.mimeType;
                        }
                    } else {
                        return signature.mimeType;
                    }
                }
            }
            
            return null;
        } catch (IOException e) {
            return null;
        }
    }
    
    /**
     * 文件签名内部类
     */
    private static class FileSignature {
        final byte[] signature;
        final String mimeType;
        final String[] extensions;
        final int checkOffset; // 需要检查的字节偏移量
        
        FileSignature(byte[] signature, String mimeType, String... extensions) {
            this(signature, mimeType, 0, extensions);
        }
        
        FileSignature(byte[] signature, String mimeType, int checkOffset, String... extensions) {
            this.signature = signature;
            this.mimeType = mimeType;
            this.extensions = extensions;
            this.checkOffset = checkOffset;
        }
    }
}
