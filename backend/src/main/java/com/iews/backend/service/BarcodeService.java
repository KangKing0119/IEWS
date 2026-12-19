package com.iews.backend.service;

import com.iews.backend.dto.BarcodeResponse;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.repository.ApiConfigRepository;
import com.iews.backend.util.HttpUtils;
import org.apache.http.HttpResponse;
import org.apache.http.util.EntityUtils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class BarcodeService {
    
    @Autowired
    private ApiConfigRepository apiConfigRepository;
    
    private static final String PATH = "/bar-code/query";
    
    /**
     * 查询条码信息
     * @param barcode 条码
     * @return 条码查询结果
     */
    public BarcodeResponse queryBarcode(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) {
            return new BarcodeResponse(false, "条码不能为空");
        }
        
        // 从数据库获取条码API配置
        Optional<ApiConfig> configOpt = apiConfigRepository.findByApiName("barcode");
        if (!configOpt.isPresent() || configOpt.get().getStatus() != 1) {
            return new BarcodeResponse(false, "条码API配置未找到或未启用");
        }
        
        ApiConfig config = configOpt.get();
        String host = config.getBaseUrl();
        String appcode = config.getApiKey();
        
        try {
            Map<String, String> headers = new HashMap<>();
            headers.put("Authorization", "APPCODE " + appcode);
            headers.put("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            
            Map<String, String> querys = new HashMap<>();
            Map<String, String> bodys = new HashMap<>();
            bodys.put("code", barcode.trim());
            
            HttpResponse response = HttpUtils.doPost(host, PATH, "POST", headers, querys, bodys);
            
            if (response.getStatusLine().getStatusCode() == 200) {
                String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");
                JSONObject json = new JSONObject(responseBody);
                
                if (json.has("data") && !json.isNull("data")) {
                    JSONObject data = json.getJSONObject("data");
                    if (data.has("goodsName") && !data.isNull("goodsName")) {
                        String goodsName = data.getString("goodsName");
                        return new BarcodeResponse(true, "查询成功", goodsName);
                    }
                }
                
                return new BarcodeResponse(false, "未找到商品信息");
            } else if (response.getStatusLine().getStatusCode() == 400) {
                return new BarcodeResponse(false, "条码格式错误");
            } else if (response.getStatusLine().getStatusCode() == 500) {
                return new BarcodeResponse(false, "商品二维码，请稍后重试");
            } else if (response.getStatusLine().getStatusCode() == 999) {
                return new BarcodeResponse(false, "查询失败，以实际返回为准");
            } else {
                return new BarcodeResponse(false, "查询服务异常");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            return new BarcodeResponse(false, "查询服务异常：" + e.getMessage());
        }
    }
}
