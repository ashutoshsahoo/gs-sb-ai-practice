package in.ashu.practice.stock;

import in.ashu.practice.dto.Stock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class StockService {

    private static final Map<Stock, Double> data = new ConcurrentHashMap<>(5);

    static {
        data.put(new Stock("Google"), 101.00);
        data.put(new Stock("Microsoft"), 100.00);
        data.put(new Stock("Nvidia"), 200.00);
    }

    Double getStockPrice(Stock stock) {
        // === Call an external service here ===
        return data.keySet().stream()
                .filter(s -> s.name().equalsIgnoreCase(stock.name()))
                .map(data::get)
                .findFirst()
                .orElse(-1.0);
    }
}
