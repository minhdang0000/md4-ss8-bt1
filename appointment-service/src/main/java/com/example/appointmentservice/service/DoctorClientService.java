package com.example.appointmentservice.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DoctorClientService {
    private final RestClient.Builder restClientBuilder;

    @CircuitBreaker(name = "doctorServiceCB", fallbackMethod = "fallbackValidateDoctor")
    public void validateDoctorExists(Long doctorId) {
        if (doctorId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Doctor Id cannot be null");
        }
        try {
            restClientBuilder.build()
                    .get()
                    .uri("http://doctor-service/api/v1/doctors/{id}", doctorId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to verify doctor");
        }
    }

    public void fallbackValidateDoctor(Long doctorId, Throwable ex) {
        if (ex instanceof ResponseStatusException rse && rse.getStatusCode() == HttpStatus.NOT_FOUND) {
            throw rse;
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Doctor service is unavailable", ex);
    }
}