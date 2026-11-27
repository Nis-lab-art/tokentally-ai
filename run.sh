#!/bin/sh
# build and run TokenTally AI (mac and linux)
#   ./run.sh cli [member]   menu on the saved data, member = nishan, abhinav, shrijana, aakriti or khem
#   ./run.sh web            web page on http://localhost:8080
#   ./run.sh check          build everything and run the build check
#   ./run.sh crawl          crawl the five pricing sites again (needs internet, about a minute)
cd "$(dirname "$0")"
case "$1" in
    crawl)
        ./mvnw -q package || exit 1
        cd core && exec java -cp target/classes tokentally.crawler.CrawlAll ../data
        ;;
    cli)
        shift
        ./mvnw -q package || exit 1
        cd cli && exec java -cp ../core/target/classes:target/classes tokentally.app.TokenTallyApp ../data "$@"
        ;;
    web)
        ./mvnw -q package || exit 1
        cd api && exec java -jar target/tokentally-api-1.0.jar
        ;;
    check)
        ./mvnw -q verify
        ;;
    *)
        echo "use: ./run.sh cli [member] | web | check | crawl"
        exit 1
        ;;
esac
