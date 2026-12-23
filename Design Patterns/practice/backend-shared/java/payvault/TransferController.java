package payvault;

import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
class TransferController {
    record TransferRequest(String from, String to, long cents) {}
    record TransferResponse(String transferId) {}

    private final IdempotentTransfers transfers;

    TransferController(IdempotentTransfers transfers) { this.transfers = transfers; }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    TransferResponse create(Principal user, @RequestHeader("Idempotency-Key") String key, @RequestBody TransferRequest body) {
        var command = new TransferCommand(body.from(), body.to(), body.cents());
        return new TransferResponse(transfers.handle(user.getName(), key, command));
    }
}
