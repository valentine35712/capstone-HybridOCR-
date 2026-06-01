package me.valentine.hybridocr;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class BenchmarkActivity extends AppCompatActivity {
    private TextView benchmarkTextView;
    private ProgressBar progressBar;
    private ExecutorService executorService;
    private BenchmarkRunner benchmarkRunner;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_benchmark);
        benchmarkTextView = findViewById(R.id.benchmark_text);
        progressBar = findViewById(R.id.benchmark_progress);
        executorService = Executors.newSingleThreadExecutor();

        benchmarkTextView.setText("Initializing OCR models...");
        progressBar.setVisibility(View.VISIBLE);

        executorService.execute(() -> {
            try {
                benchmarkRunner = new BenchmarkRunner(this);
                runOnUiThread(this::runBenchmark);
            } catch (IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    benchmarkTextView.setText("Failed to load models: " + e.getMessage());
                });
            }
        });
    }
    private void runBenchmark() {
        progressBar.setVisibility(View.VISIBLE);
        executorService.execute(() -> {
            try {
                String report = benchmarkRunner.run();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    benchmarkTextView.setText(report);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    benchmarkTextView.setText("Benchmark failed: " + e.getMessage());
                });
            }
        });
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (benchmarkRunner != null) {
            benchmarkRunner.close();
        }
        executorService.shutdown();
    }
}
