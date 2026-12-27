#!/bin/bash

# Inicia o servidor do miniTruco e o reinicia quando o JAR é modificado.
#
# Esse reinício é feito com um "soft shutdown" do servidor (enviando um SIGUSR1
# para que ele libere a porta) e subindo uma nova instância imediatamente*; dessa
# forma os jogadores podem finalizar partidas em andamento, mas novas conexões
# vão para o servidor novo.
#
# * na real uns 2-3 segundos pra garantir que o .jar novo está finalizado

if [ -z "$1" ]; then
    echo "Erro: é necessário fornecer o caminho do arquivo JAR como parâmetro."
    echo "Exemplo de uso: $0 /caminho/do/arquivo.jar"
    exit 1
fi

jar="$1"
servidor_pid=""

inicia_servidor() {
    java --enable-preview -jar "$jar" &
    servidor_pid=$! # $! contém o PID do último processo em background
}

shutdown_suave_do_servidor() {
    if [ -n "$servidor_pid" ]; then
        echo "Enviando sinal SIGUSR1 para o servidor no PID: $servidor_pid"
        kill -SIGUSR1 "$servidor_pid"
    fi
}

servidor_em_execucao() {
    if ps -p "$servidor_pid" >/dev/null; then
        return 0
    else
        return 1
    fi
}

aguarda_mudanca_no_jar() {
    # Observa o diretório, e não o arquivo: o Gradle substitui o .jar por um
    # arquivo novo, e um watch no arquivo antigo (que o servidor mantém aberto)
    # nunca dispararia. Em background para não bloquear o SIGTERM.
    (inotifywait -e close_write --include "/$(basename "$jar")\$" "$(dirname "$jar")") &
    inotify_pid=$!
    # Também acorda se o servidor morrer sozinho (ex.: porta ainda ocupada pela
    # instância anterior), para que o supervisor possa reiniciar o launcher
    wait -n "$inotify_pid" "$servidor_pid"
    if ! servidor_em_execucao; then
        echo "Servidor (PID $servidor_pid) finalizou sozinho; saindo para o supervisor reiniciar."
        kill "$inotify_pid" 2>/dev/null
        exit 1
    fi
}

aguarda_o_novo_jar_estar_pronto() {
    while [ ! -e "$jar" ]; do
        sleep 1
    done
    sleep 2 # Para ter certeza que o jar foi completamente salvo
}

# Se o launcher for finalizado, finaliza o servidor também
trap 'shutdown_suave_do_servidor; exit 0' SIGTERM

###### O script efetivamente começa aqui ######

while true; do
    inicia_servidor
    aguarda_mudanca_no_jar
    shutdown_suave_do_servidor
    aguarda_o_novo_jar_estar_pronto
done
