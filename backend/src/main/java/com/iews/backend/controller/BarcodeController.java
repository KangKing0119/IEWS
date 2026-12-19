package com.iews.backend.controller;

import com.iews.backend.dto.BarcodeResponse;
import com.iews.backend.service.BarcodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/barcode")
public class BarcodeController {
    
    @Autowired
    private BarcodeService barcodeService;
    
    /**
     * 条码查询接口
     * @param barcode 条码
     * @return 查询结果
     */
    @PostMapping("/query")
    public BarcodeResponse queryBarcode(@RequestParam String barcode) {
        return barcodeService.queryBarcode(barcode);
    }
}
