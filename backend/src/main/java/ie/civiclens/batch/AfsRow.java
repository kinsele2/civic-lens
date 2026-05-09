package ie.civiclens.batch;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class AfsRow {
    @CsvBindByName(column = "Year")
    private String year;

    @CsvBindByName(column = "Service")
    private String service;

    @CsvBindByName(column = "Adopted Estimate")
    private String adoptedEstimate;

    @CsvBindByName(column = "Revised Estimate")
    private String revisedEstimate;

    @CsvBindByName(column = "Actual")
    private String actual;
}
