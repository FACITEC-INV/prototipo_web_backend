package py.edu.facitec.pinv01_267.pinv01_267_ws.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.Data;

@Data
public class ReadingAverageDto {

    private Integer year;
    private Integer month;
    private Integer day;
    private Integer hour;
    private String hourStr;   // <── NUEVO

    private Double ph;
    @JsonProperty("do")
    @JsonAlias("od")
    private Double DO;
    @JsonAlias("con")
    private Double ec;
    @JsonAlias("tsd")
    private Double tds;
    @JsonAlias("tur")
    private Double turb;
    @JsonAlias("tem")
    private Double temp;

    // Constructor para promedios por hora
    public ReadingAverageDto(Integer year, Integer month, Integer day, Integer hour,
                              Double ph, Double DO, Double ec, Double tds, Double turb, Double temp) {

        this.year = year;
        this.month = month;
        this.day = day;
        this.hour = hour;
        this.ph = ph;
        this.DO = DO;
        this.ec = ec;
        this.tds = tds;
        this.turb = turb;
        this.temp = temp;

        if (hour != null) {
            this.hourStr = String.format("%02d:00 a %02d:59", hour, hour);
        }
    }

    // Constructor para promedios por día
    public ReadingAverageDto(Integer year, Integer month, Integer day,
                              Double ph, Double DO, Double ec, Double tds, Double turb, Double temp) {
        this(year, month, day, null, ph, DO, ec, tds, turb, temp);
    }

    // Constructor para promedios por mes
    public ReadingAverageDto(Integer year, Integer month,
                              Double ph, Double DO, Double ec, Double tds, Double turb, Double temp) {
        this(year, month, null, null, ph, DO, ec, tds, turb, temp);
    }
}
