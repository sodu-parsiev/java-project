package com.pakskiy.smpp.rest;

import com.pakskiy.smpp.dto.ClientRequestDto;
import com.pakskiy.smpp.dto.ClientResponseDto;
import com.pakskiy.smpp.service.SmppClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smpp")
@RequiredArgsConstructor
public class SmppRestControllerV1 {
    private final SmppClientService smppClientService;

    /**
     * Create new SMPP client
     */
    @PostMapping("/create")
    public ResponseEntity<ClientResponseDto> create(@Valid @RequestBody ClientRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(smppClientService.createClient(dto));
    }

    /**
     * Start existing SMPP client
     */
    @PostMapping("/start/{id}")
    public ResponseEntity<ClientResponseDto> start(@PathVariable long id) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(smppClientService.startClient(id));
    }

    /**
     * Stop SMPP client
     */
    @PostMapping("/stop/{id}")
    public ResponseEntity<String> stop(@PathVariable long id) {
        smppClientService.stopClient(id);
        return ResponseEntity.ok("SMPP client stopped successfully");
    }

    /**
     * Update SMPP client
     */
    @PutMapping("/update")
    public ResponseEntity<String> update(@Valid @RequestBody ClientRequestDto dto) {
        smppClientService.updateClient(dto);
        return ResponseEntity.ok("SMPP client updated successfully");
    }

    /**
     * Get SMPP client
     */
    @GetMapping("/{id}")
    public ResponseEntity<ClientResponseDto> getClientById(@PathVariable Long id) {
        return ResponseEntity.ok(smppClientService.getClientById(id));
    }

    /**
     * List SMPP clients
     */
    @GetMapping("/list/by-connection/{connectionName}")
    public ResponseEntity<List<ClientResponseDto>> listByConnection(@PathVariable String connectionName) {
        return ResponseEntity.ok(smppClientService.list(connectionName));
    }

    @GetMapping("/list")
    public ResponseEntity<List<ClientResponseDto>> list() {
        return ResponseEntity.ok(smppClientService.list(null));
    }

    @PostMapping("/list/by-names")
    public ResponseEntity<List<ClientResponseDto>> getByNames(@RequestBody List<String> names) {
        return ResponseEntity.ok(smppClientService.listByNames(names));
    }
}