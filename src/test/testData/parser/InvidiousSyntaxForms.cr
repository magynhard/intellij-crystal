def watch_page(option, buttons, renderer, video_id)
  rate = (option["bitrate"]?.try &.as_i./ 1000)
  likes = buttons.find(&.dig?("a", "b").=== "LIKE")
  desc = parse_description(renderer.try &.dig?("desc"), video_id)
  {rate, likes, desc}
end

macro templated(_filename, template = "template")
  {{ filename = "views/" + _filename + ".ecr" }}
  {{ namespace = Routes::API::V1 }}
  render {{ filename }}, {{ namespace }}
end

def query_subs(view_name, query)
  PG_DB.query_all(<<-SQL,
    SELECT id FROM #{view_name}
    SQL
    query.text,
    as: ChannelVideo
  )
end
