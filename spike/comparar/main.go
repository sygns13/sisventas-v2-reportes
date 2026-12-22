// Comparar (spike 12-reportes T2): salidas del spike frente a los dorados de T1, con la misma conversión de T1
// (documento.go de caracterizacion). El XLSX se compara fila por fila. El PDF, por bloques (cabecera y cada fila
// de datos): el mismo conjunto de palabras, porque otra fuente parte las líneas en otro sitio.
package main

import (
	"encoding/json"
	"fmt"
	"os"
	"os/exec"
	"regexp"
	"slices"
	"strings"

	"spike/documento"
)

type dorado struct {
	Pasos []struct {
		Nombre string `json:"nombre"`
		Cuerpo struct {
			Texto []string `json:"texto"`
			Hojas []struct {
				Filas []string `json:"filas"`
			} `json:"hojas"`
		} `json:"cuerpo"`
	} `json:"pasos"`
}

var (
	hoyFila  = regexp.MustCompile(`^(,*)\d{2}/\d{2}/\d{4}(,+\d*,*|\s+Página.*)$`)
	hoyTique = regexp.MustCompile(`(FECHA DE IMPRESIÓN:\s*)\d{2}/\d{2}/\d{4}`)
	inicio   = regexp.MustCompile(`^(\d+  Sede|\d+\.\d  |OP\. GRABADA|<HOY>)`)
	fallos   int
)

func fatal(err error) {
	if err != nil {
		fmt.Println("ERROR", err)
		os.Exit(2)
	}
}

func normalizar(l string) string {
	return hoyTique.ReplaceAllString(hoyFila.ReplaceAllString(l, "$1<HOY>$2"), "$1<HOY>")
}

func lineas(v []any) []string {
	out := make([]string, len(v))
	for i, l := range v {
		out[i] = normalizar(l.(string))
	}
	return out
}

func bloques(ls []string) [][]string {
	out := [][]string{{}}
	for _, l := range ls {
		if inicio.MatchString(l) {
			out = append(out, nil)
		}
		out[len(out)-1] = append(out[len(out)-1], strings.Fields(l)...)
	}
	for _, b := range out {
		slices.Sort(b)
	}
	return out
}

func informe(nombre string, ok bool, detalle string) {
	estado := "IGUAL"
	if !ok {
		estado = "DISTINTO"
		fallos++
	}
	fmt.Printf("%-9s %-28s %s\n", estado, nombre, detalle)
}

func salida(cmd string, args ...string) string {
	b, err := exec.Command(cmd, args...).Output()
	if err != nil {
		return fmt.Sprintf("<error %s: %v>", cmd, err)
	}
	return string(b)
}

func leerDorado(ruta, paso string) (texto, filas []string) {
	b, err := os.ReadFile(ruta)
	fatal(err)
	var d dorado
	fatal(json.Unmarshal(b, &d))
	for _, p := range d.Pasos {
		if p.Nombre == paso {
			if len(p.Cuerpo.Hojas) > 0 {
				filas = p.Cuerpo.Hojas[0].Filas
			}
			return p.Cuerpo.Texto, filas
		}
	}
	fatal(fmt.Errorf("%s: sin paso %s", ruta, paso))
	return nil, nil
}

func compararPDF(nombre, pdf, oro string) {
	want, _ := leerDorado(oro, "pdf")
	got := lineas(documento.Lineas(salida("pdftotext", "-layout", "-enc", "UTF-8", pdf, "-")))
	bw, bg := bloques(want), bloques(got)
	iguales := 0
	for i := range want {
		if i < len(got) && got[i] == want[i] {
			iguales++
		}
	}
	ok := slices.EqualFunc(bw, bg, slices.Equal[[]string])
	informe(nombre, ok, fmt.Sprintf("%d bloques; líneas idénticas en su posición: %d de %d", len(bw), iguales, len(want)))
	if !ok {
		for i := range max(len(bw), len(bg)) {
			var w, g []string
			if i < len(bw) {
				w = bw[i]
			}
			if i < len(bg) {
				g = bg[i]
			}
			if !slices.Equal(w, g) {
				fmt.Printf("    bloque %d\n      dorado: %v\n      spike:  %v\n", i, w, g)
			}
		}
	}
}

func main() {
	dir, oro := os.Args[1], os.Args[2]
	compararPDF("ventas.pdf", dir+"/ventas-pdf.pdf", oro+"/ventas-generales.json")
	compararPDF("ticket.pdf", dir+"/ticket.pdf", oro+"/ticket-factura.json")

	b, err := os.ReadFile(dir + "/ventas-xlsx.xlsx")
	fatal(err)
	hojas, err := documento.CSV(b)
	fatal(err)
	got := lineas(hojas[0].(map[string]any)["filas"].([]any))
	_, want := leerDorado(oro+"/ventas-generales.json", "xlsx")
	informe("ventas.xlsx", slices.Equal(got, want), fmt.Sprintf("%d filas CSV", len(want)))
	if !slices.Equal(got, want) {
		for i := range max(len(want), len(got)) {
			w, g := "<falta>", "<falta>"
			if i < len(want) {
				w = want[i]
			}
			if i < len(got) {
				g = got[i]
			}
			if w != g {
				fmt.Printf("    fila %d\n      dorado: %s\n      spike:  %s\n", i+1, w, g)
			}
		}
	}

	// El dorado no tiene el QR (es una imagen): se decodifica y se compara con la expresión de la plantilla.
	qr := "20000000001 | FACTURA | FA01-00000016 | 8.70 | 57.00 | 17/01/2024 | RUC | 90000160000 | "
	salida("pdftoppm", "-r", "300", dir+"/ticket.pdf", "/tmp/ticket")
	leido := strings.TrimSuffix(salida("sh", "-c", "zbarimg -q --raw /tmp/ticket*.ppm"), "\n")
	informe("QR del ticket", leido == qr, fmt.Sprintf("%q", leido))

	for _, f := range []string{"ventas-pdf.pdf", "ticket.pdf"} {
		tabla := strings.Split(strings.TrimSpace(salida("pdffonts", dir+"/"+f)), "\n")
		ok := len(tabla) > 2
		for _, l := range tabla[min(2, len(tabla)):] {
			ok = ok && strings.Contains(l, "+Inter") && strings.Contains(l, "yes yes")
		}
		informe("fuentes de "+f, ok, "solo Inter, embebida y en subconjunto")
		fmt.Println("    " + strings.Join(tabla[min(2, len(tabla)):], "\n    "))
	}
	if fallos > 0 {
		os.Exit(1)
	}
}
