# HyperOS usa UID per le stime e Uid anche per il traffico mobile.
# Limita la lettura alla sezione energetica, indipendentemente dalle maiuscole.
{ sub(/\r$/, "") }
/^[[:space:]]*Estimated power use/ { energy=1; print; next }
/^[[:space:]]*Per-app mobile ms per packet:/ { energy=0 }
/^[[:space:]]*(Time on battery:|Screen on:|Time on battery screen off:|Device idle mode enabled:)/ { print; next }
energy && /Computed drain:/ { print; next }
energy && tolower($1)=="uid" && $2 ~ /^[a-zA-Z0-9]+:$/ && $3 ~ /^[0-9]+([.][0-9]+)?([Ee][+-]?[0-9]+)?$/ && !/packets over/ {
    print "  UID", $2, $3
}
