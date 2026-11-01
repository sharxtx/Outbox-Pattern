package com.prototypes.outboxpattern.shipping.controller;


import com.prototypes.outboxpattern.shipping.entity.Shipment;
import com.prototypes.outboxpattern.shipping.enums.ShippingCarrier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shipping")
public class ShipmentController {

    @PutMapping("/")
    public ResponseEntity<String> updateShippingStatus(@RequestBody Shipment shipment) {
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
