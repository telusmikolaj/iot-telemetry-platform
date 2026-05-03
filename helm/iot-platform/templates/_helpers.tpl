{{- define "iot-platform.name" -}}
{{- .Chart.Name -}}
{{- end -}}

{{- define "iot-platform.fullname" -}}
{{- printf "%s" (include "iot-platform.name" .) -}}
{{- end -}}
