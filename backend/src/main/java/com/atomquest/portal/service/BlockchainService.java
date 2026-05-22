package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.model.Goal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.FunctionReturnDecoder;
import org.web3j.abi.datatypes.DynamicArray;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.generated.Bytes32;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.http.HttpService;
import org.web3j.utils.Numeric;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class BlockchainService {

    private final AtomQuestProperties properties;
    private final ObjectMapper objectMapper;
    private final IntegrationModeService integrationModeService;
    private final Map<String, List<String>> mockStorage = new ConcurrentHashMap<>();

    public BlockchainService(
            AtomQuestProperties properties,
            ObjectMapper objectMapper,
            IntegrationModeService integrationModeService
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.integrationModeService = integrationModeService;
        loadMockLedger();
    }

    public String hashGoalState(Goal goal) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", goal.getId().toString());
        payload.put("employee_id", goal.getEmployee().getId().toString());
        payload.put("cycle_id", goal.getCycle().getId().toString());
        payload.put("thrust_area", goal.getThrustArea());
        payload.put("title", goal.getTitle());
        payload.put("description", goal.getDescription());
        payload.put("uom_type", goal.getUomType().getValue());
        payload.put("target_value", goal.getTargetValue());
        payload.put("target_date", goal.getTargetDate() != null ? goal.getTargetDate().toString() : null);
        payload.put("weightage", goal.getWeightage());
        payload.put("status", goal.getStatus().getValue());
        return hashPayload(payload);
    }

    public String hashAuditPayload(Map<String, Object> payload) {
        return hashPayload(payload);
    }

    public String publishHash(UUID goalId, String dataHash) {
        if (integrationModeService.isBlockchainLive()) {
            return publishLive(goalId, dataHash);
        }
        return publishMock(goalId, dataHash);
    }

    public Map<String, Object> verifyGoalOnChain(UUID goalId, String expectedHash, String txHash) {
        long goalSuffix = Math.floorMod(goalId.getLeastSignificantBits(), 10_000L);
        String scanBase = properties.getIntegrations().getBlockchain().getPolygonScanBaseUrl();
        if (scanBase.endsWith("/")) {
            scanBase = scanBase.substring(0, scanBase.length() - 1);
        }

        if (!integrationModeService.isBlockchainLive()) {
            List<String> hashes = mockStorage.getOrDefault(goalId.toString(), List.of());
            boolean verified = hashes.contains(expectedHash);
            String mockTx = txHash != null ? txHash
                    : (verified ? "0xmock" + expectedHash.substring(0, Math.min(16, expectedHash.length()))
                    + String.format("%04d", goalSuffix) : null);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("verified", verified);
            result.put("tx_hash", mockTx);
            result.put("polygon_scan_url", mockTx != null ? scanBase + "/" + mockTx : null);
            return result;
        }

        try {
            Web3j web3j = buildWeb3j();
            String contractAddress = properties.getIntegrations().getBlockchain().getPolygonContractAddress();
            Function function = new Function(
                    "getHashes",
                    List.of(new Uint256(goalIdToUint(goalId))),
                    List.of(new org.web3j.abi.TypeReference<DynamicArray<Bytes32>>() {}));

            String encoded = FunctionEncoder.encode(function);
            String value = web3j.ethCall(
                    Transaction.createEthCallTransaction(null, contractAddress, encoded),
                    DefaultBlockParameterName.LATEST).send().getValue();

            List<org.web3j.abi.datatypes.Type> decoded = FunctionReturnDecoder.decode(value, function.getOutputParameters());
            boolean verified = false;
            if (!decoded.isEmpty() && decoded.get(0) instanceof DynamicArray<?> array) {
                byte[] expectedBytes = Numeric.hexStringToByteArray("0x" + expectedHash);
                for (Object item : array.getValue()) {
                    if (item instanceof Bytes32 bytes32
                            && java.util.Arrays.equals(bytes32.getValue(), expectedBytes)) {
                        verified = true;
                        break;
                    }
                }
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("verified", verified);
            result.put("tx_hash", txHash);
            result.put("polygon_scan_url", txHash != null ? scanBase + "/" + txHash : null);
            return result;
        } catch (Exception ex) {
            log.error("Blockchain verify failed for goal {}", goalId, ex);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("verified", false);
            result.put("tx_hash", txHash);
            result.put("polygon_scan_url", null);
            result.put("error", ex.getMessage());
            return result;
        }
    }

    private String publishMock(UUID goalId, String dataHash) {
        long goalSuffix = Math.floorMod(goalId.getLeastSignificantBits(), 10_000L);
        String txHash = "0xmock" + dataHash.substring(0, Math.min(16, dataHash.length()))
                + String.format("%04d", goalSuffix);
        mockStorage.computeIfAbsent(goalId.toString(), ignored -> new ArrayList<>()).add(dataHash);
        persistMockLedger();
        log.info("Mock blockchain record goal_id={} hash={} tx={}", goalId, dataHash.substring(0, 12), txHash);
        return txHash;
    }

    private String publishLive(UUID goalId, String dataHash) {
        AtomQuestProperties.Integrations.Blockchain blockchain = properties.getIntegrations().getBlockchain();
        if (blockchain.getPolygonContractAddress().isBlank() || blockchain.getPolygonPrivateKey().isBlank()) {
            throw new IllegalStateException("Polygon credentials not configured");
        }

        try {
            Web3j web3j = buildWeb3j();
            Credentials credentials = Credentials.create(blockchain.getPolygonPrivateKey());
            String contractAddress = blockchain.getPolygonContractAddress();

            Function function = new Function(
                    "recordHash",
                    List.of(new Uint256(goalIdToUint(goalId)), new Bytes32(Numeric.hexStringToByteArray("0x" + dataHash))),
                    Collections.emptyList());
            String encoded = FunctionEncoder.encode(function);

            BigInteger nonce = web3j.ethGetTransactionCount(credentials.getAddress(), DefaultBlockParameterName.PENDING)
                    .send().getTransactionCount();
            BigInteger gasPrice = web3j.ethGasPrice().send().getGasPrice();
            BigInteger chainId = web3j.ethChainId().send().getChainId();

            RawTransaction rawTransaction = RawTransaction.createTransaction(
                    nonce,
                    gasPrice,
                    BigInteger.valueOf(200_000L),
                    contractAddress,
                    encoded);

            byte[] signed = TransactionEncoder.signMessage(rawTransaction, chainId.longValue(), credentials);
            EthSendTransaction response = web3j.ethSendRawTransaction(Numeric.toHexString(signed)).send();
            if (response.hasError()) {
                throw new IllegalStateException(response.getError().getMessage());
            }
            return response.getTransactionHash();
        } catch (Exception ex) {
            log.error("Live blockchain publish failed for goal {}", goalId, ex);
            throw new IllegalStateException("Live blockchain publish failed", ex);
        }
    }

    private Web3j buildWeb3j() {
        return Web3j.build(new HttpService(properties.getIntegrations().getBlockchain().getPolygonRpcUrl()));
    }

    private BigInteger goalIdToUint(UUID goalId) {
        return new BigInteger(1, goalIdToBytes(goalId));
    }

    private byte[] goalIdToBytes(UUID goalId) {
        byte[] bytes = new byte[16];
        long msb = goalId.getMostSignificantBits();
        long lsb = goalId.getLeastSignificantBits();
        for (int i = 0; i < 8; i++) {
            bytes[i] = (byte) (msb >>> 8 * (7 - i));
            bytes[8 + i] = (byte) (lsb >>> 8 * (7 - i));
        }
        return bytes;
    }

    private String hashPayload(Map<String, Object> payload) {
        try {
            ObjectMapper canonical = objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            String raw = canonical.writeValueAsString(payload);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Failed to hash payload", ex);
        }
    }

    private void loadMockLedger() {
        Path ledgerPath = resolveMockLedgerPath();
        if (!Files.exists(ledgerPath)) {
            return;
        }
        try {
            Map<String, List<String>> loaded = objectMapper.readValue(
                    ledgerPath.toFile(), new TypeReference<Map<String, List<String>>>() {});
            mockStorage.clear();
            mockStorage.putAll(loaded);
        } catch (IOException ex) {
            log.warn("Failed to load mock blockchain ledger: {}", ex.getMessage());
        }
    }

    private void persistMockLedger() {
        Path ledgerPath = resolveMockLedgerPath();
        try {
            Files.createDirectories(ledgerPath.getParent());
            objectMapper.writeValue(ledgerPath.toFile(), mockStorage);
        } catch (IOException ex) {
            log.warn("Failed to persist mock blockchain ledger: {}", ex.getMessage());
        }
    }

    private Path resolveMockLedgerPath() {
        String configured = properties.getIntegrations().getBlockchain().getMockLedgerPath();
        return Path.of(System.getProperty("user.dir")).resolve(configured);
    }
}
