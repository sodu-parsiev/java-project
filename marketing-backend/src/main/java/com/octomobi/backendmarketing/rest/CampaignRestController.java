package com.octomobi.backendmarketing.rest;

import com.octomobi.backendmarketing.service.CampaignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CampaignRestController {
    private final CampaignService campaignService;

//    @PostMapping(value = "/campaigns", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public ResponseEntity<String> save(@RequestPart("dto") CampaignRequestDto dto,
//                                         @RequestPart(value = "file", required = false) MultipartFile file) {
//        dto.setFile(file);
//        log.info("Campaign save {}", dto);
//        return ResponseEntity.status(HttpStatus.CREATED).body(campaignService.save(dto));
//    }
}